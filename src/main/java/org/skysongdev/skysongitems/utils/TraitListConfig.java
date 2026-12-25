package org.skysongdev.skysongitems.utils;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.skysongdev.skysongitems.api.ExtraLorePosition;
import org.skysongdev.skysongitems.api.LoreSection;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Reads the settings of a {@code type: traitlist} entry in config.yml:
 * <pre>
 * categories: [Weapon]          # traittype values to list, case ignored
 * position: "above functional"  # above/below physical|functional|skill, after lore or after traits
 * spacing: "paragraph"          # paragraph, joined or sameline (see below)
 * listseparator: " | "          # sameline only: between the list and the text it continues
 * weight: 0                     # among trait lists at one position, highest first
 * header: "Weapon traits:"      # optional
 * prefix: "- "                 # optional, before every entry
 * entry: "$name $ref1{, $ref2}" # $name, $description, $ref1..$ref9; a trait's listentry wins
 * layout: "lines"               # lines (one per trait) or inline
 * separator: ", "               # between entries on one line
 * arrays: "joined"              # array tags: joined, entries or sublist (inline: as entries)
 * arrayseparator: ", "          # joined only: between an array's values
 * subentry: "  - $value"        # sublist only: the line under the entry for each value
 * </pre>
 * {@code before} and {@code after} may stand for above and below, and a section may be
 * named like its command: physdesc, funcdesc, skilldesc. Below a section or after the
 * traits, the spacing is how the list meets the section or the list before it: a blank
 * line, the next line, or the same line after the list separator. Above a section, it is
 * how the section meets the list, and a sameline list also shares a line with the list
 * before it.
 */
final class TraitListConfig {
    private static final ExtraLorePosition DEFAULT_POSITION = ExtraLorePosition.afterTraits();
    /** Whether each word puts the list above its section rather than below it. */
    private static final Map<String, Boolean> SIDES = Map.of("above", true, "before", true, "below", false, "after", false);
    private static final Map<String, LoreSection> SECTION_NAMES = Map.of(
            "physical", LoreSection.PHYSICAL, "physdesc", LoreSection.PHYSICAL,
            "functional", LoreSection.FUNCTIONAL, "function", LoreSection.FUNCTIONAL, "funcdesc", LoreSection.FUNCTIONAL,
            "skill", LoreSection.SKILL, "skilldesc", LoreSection.SKILL);

    private TraitListConfig() {
    }

    static TraitListTrait.Spec spec(ConfigurationSection config, String id) {
        TraitListFormat format = new TraitListFormat(config.getString("header"), config.getString("prefix"),
                config.getString("entry"), "inline".equalsIgnoreCase(config.getString("layout")), config.getString("separator"),
                ArrayLore.read(config, id));
        return new TraitListTrait.Spec(config.getStringList("categories"), placement(config, id, DEFAULT_POSITION), format);
    }

    /**
     * Where a trait's lines go and how they meet what is next to them: the {@code position},
     * {@code spacing}, {@code listseparator} and {@code weight} keys that trait lists and
     * printable traits share. A missing or unknown position gives the default one.
     */
    static TraitListTrait.Placement placement(ConfigurationSection config, String id, ExtraLorePosition defaultPosition) {
        return new TraitListTrait.Placement(position(config.getString("position"), id, defaultPosition),
                LoreSpacing.parse(config.getString("spacing")), config.getString("listseparator"), config.getInt("weight"));
    }

    private static ExtraLorePosition position(String text, String id, ExtraLorePosition defaultPosition) {
        if (text == null) {
            return defaultPosition;
        }
        Optional<ExtraLorePosition> parsed = parsePosition(text);
        if (parsed.isEmpty()) {
            Bukkit.getLogger().warning("Trait " + id + " has an unknown position '" + text + "'; drawing it "
                    + defaultPosition + ". Use above/below physical, functional or skill, after lore or after traits.");
        }
        return parsed.orElse(defaultPosition);
    }

    /** The position this text names, such as "above functional", "after lore" or "after traits". */
    static Optional<ExtraLorePosition> parsePosition(String text) {
        String[] words = text.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length != 2) {
            return Optional.empty();
        }
        if ("after".equals(words[0]) && "traits".equals(words[1])) {
            return Optional.of(ExtraLorePosition.afterTraits());
        }
        if ("after".equals(words[0]) && "lore".equals(words[1])) {
            return Optional.of(ExtraLorePosition.afterLore());
        }
        Boolean above = SIDES.get(words[0]);
        LoreSection section = SECTION_NAMES.get(words[1]);
        if (above == null || section == null) {
            return Optional.empty();
        }
        return Optional.of(above ? ExtraLorePosition.above(section) : ExtraLorePosition.below(section));
    }
}
