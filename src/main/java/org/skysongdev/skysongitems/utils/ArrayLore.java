package org.skysongdev.skysongitems.utils;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * How lore shows the values of an array tag, the {@code arrays}, {@code arrayseparator} and
 * {@code subentry} keys of printable traits and trait lists in config.yml. An empty array
 * counts as no value.
 *
 * @param mode      joined on one line, one line or entry per value, or one sub-line per value
 * @param separator what goes between joined values
 * @param subentry  each sub-line, with {@code $value} standing for the value
 */
public record ArrayLore(Mode mode, String separator, String subentry) {
    /** The values joined by ", ", with sub-lines of "  - value" when set to sublist. */
    public static final ArrayLore DEFAULT = new ArrayLore(Mode.JOINED, null, null);
    public static final String DEFAULT_SEPARATOR = ", ";
    public static final String DEFAULT_SUBENTRY = "  - $value";
    static final String MODE_KEY = "arrays";
    static final String SEPARATOR_KEY = "arrayseparator";
    static final String SUBENTRY_KEY = "subentry";

    /** How an array's values are laid out. */
    public enum Mode {
        /** Every value in its place, joined by the separator. */
        JOINED,
        /** The line, or the trait's entry in a list, once for each value. */
        ENTRIES,
        /** The line or entry once without the array, then a sub-line for each value. */
        SUBLIST;

        /** The mode with this config name, case ignored. */
        public static Optional<Mode> parse(String name) {
            for (Mode mode : values()) {
                if (mode.name().equalsIgnoreCase(name)) {
                    return Optional.of(mode);
                }
            }
            return Optional.empty();
        }
    }

    public ArrayLore {
        Objects.requireNonNull(mode, "mode");
        separator = Objects.requireNonNullElse(separator, DEFAULT_SEPARATOR);
        subentry = Objects.requireNonNullElse(subentry, DEFAULT_SUBENTRY);
    }

    /** Reads the {@code arrays}, {@code arrayseparator} and {@code subentry} keys of a trait. */
    static ArrayLore read(ConfigurationSection config, String traitId) {
        Mode mode = mode(config, MODE_KEY, traitId).orElse(Mode.JOINED);
        return new ArrayLore(mode, config.getString(SEPARATOR_KEY), config.getString(SUBENTRY_KEY));
    }

    /** The mode a trait's key names, or empty with a warning when it names none. */
    static Optional<Mode> mode(ConfigurationSection config, String key, String traitId) {
        String name = config.getString(key);
        if (name == null) {
            return Optional.empty();
        }
        Optional<Mode> mode = Mode.parse(name);
        if (mode.isEmpty()) {
            Bukkit.getLogger().warning("Trait " + traitId + " has an unknown " + key + " '" + name
                    + "'. Use joined, entries or sublist.");
        }
        return mode;
    }

    /** This layout with another mode. */
    public ArrayLore withMode(Mode other) {
        return new ArrayLore(other, separator, subentry);
    }

    /** This layout with another sub-line, or the same when none is given. */
    public ArrayLore withSubentry(String other) {
        return other == null ? this : new ArrayLore(mode, separator, other);
    }

    /** The values joined by the separator, or empty when there are none. */
    public Optional<String> joined(List<String> values) {
        return values.isEmpty() ? Optional.empty() : Optional.of(String.join(separator, values));
    }

    /** The sub-line that shows this value. */
    public String subentryFor(String value) {
        return subentry.replace("$value", value);
    }

    /** The text of each element of a stored array value. */
    static List<String> elements(List<?> array) {
        return array.stream().map(String::valueOf).toList();
    }

    /** The text of a stored tag value: its elements joined for an array, or empty for an empty one. */
    Optional<String> text(Object value) {
        return value instanceof List<?> array ? joined(elements(array)) : Optional.of(value.toString());
    }
}
