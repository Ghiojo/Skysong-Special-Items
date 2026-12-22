package org.skysongdev.skysongitems.brewing;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.api.BrewScoop;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Logger;

/**
 * The scoops in {@code config.yml} under {@code brewing.scoops}, which take brews out of
 * TheBrewingProject cauldrons. Reads and writes that section; who may scoop what is
 * decided from it by {@link #forRecipe} and {@link #bottleAllowed}.
 */
public final class ScoopRegistry {
    /** Where the scoops live in {@code config.yml}. */
    public static final String SECTION = "brewing.scoops";
    private static final String ITEM = "item";
    private static final String RECIPES = "recipes";
    private static final String PERMISSION = "permission";
    private static final String WEAR = "wear";
    private static final String USES = "uses";
    private static final String COST = "cost";
    private static final String CONSUME = "consume_when_empty";

    private final Map<String, BrewScoop> scoops = new TreeMap<>();

    /** Replaces the scoops with the ones in the config, logging and skipping any that can't be read. */
    public void load(FileConfiguration config, Logger logger) {
        scoops.clear();
        ConfigurationSection section = config.getConfigurationSection(SECTION);
        if (section == null) {
            return;
        }
        for (String name : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(name);
            if (entry == null) {
                logger.warning(SECTION + "." + name + " is not a section, so that scoop is skipped.");
                continue;
            }
            try {
                BrewScoop scoop = read(name.toLowerCase(Locale.ROOT), entry);
                scoops.put(scoop.name(), scoop);
            } catch (IllegalArgumentException e) {
                logger.warning(SECTION + "." + name + " is skipped: " + e.getMessage());
            }
        }
    }

    private static BrewScoop read(String name, ConfigurationSection entry) {
        String item = BrewScoop.DEFAULT.equals(name) ? "minecraft:glass_bottle" : entry.getString(ITEM);
        if (item == null) {
            throw new IllegalArgumentException("it has no '" + ITEM + "'");
        }
        ScoopItems.requireValid(item);
        return new BrewScoop(name, item, Set.copyOf(entry.getStringList(RECIPES)), entry.getString(PERMISSION), readWear(entry));
    }

    private static BrewScoop.@Nullable Wear readWear(ConfigurationSection entry) {
        ConfigurationSection wear = entry.getConfigurationSection(WEAR);
        if (wear == null) {
            return null;
        }
        String uses = wear.getString(USES, "");
        BrewScoop.Meter meter;
        try {
            meter = BrewScoop.Meter.valueOf(uses.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("its wear uses '" + uses + "'; use hp or charges", e);
        }
        return new BrewScoop.Wear(meter, wear.getInt(COST, 1), wear.getBoolean(CONSUME, false));
    }

    /** Every scoop, by name in alphabetical order. */
    public List<BrewScoop> all() {
        return List.copyOf(scoops.values());
    }

    public Optional<BrewScoop> get(String name) {
        return Optional.ofNullable(scoops.get(name));
    }

    /** Adds or replaces the scoop and writes it into the config, which the caller saves. */
    public void put(BrewScoop scoop, FileConfiguration config) {
        ScoopItems.requireValid(scoop.item());
        scoops.put(scoop.name(), scoop);
        String path = SECTION + "." + scoop.name();
        config.set(path, null);
        if (!BrewScoop.DEFAULT.equals(scoop.name())) {
            config.set(path + "." + ITEM, scoop.item());
        }
        config.set(path + "." + RECIPES, new ArrayList<>(new TreeSet<>(scoop.recipes())));
        config.set(path + "." + PERMISSION, scoop.permission());
        if (scoop.wear() != null) {
            config.set(path + "." + WEAR + "." + USES, scoop.wear().uses().name().toLowerCase(Locale.ROOT));
            config.set(path + "." + WEAR + "." + COST, scoop.wear().cost());
            config.set(path + "." + WEAR + "." + CONSUME, scoop.wear().consumeWhenEmpty());
        }
    }

    /** Removes the scoop from this registry and the config, which the caller saves. */
    public boolean remove(String name, FileConfiguration config) {
        if (scoops.remove(name) == null) {
            return false;
        }
        config.set(SECTION + "." + name, null);
        return true;
    }

    /** The scoops listing this recipe, the glass bottle's {@value BrewScoop#DEFAULT} included. */
    public List<BrewScoop> forRecipe(String recipe) {
        return scoops.values().stream().filter(scoop -> scoop.allows(recipe)).toList();
    }

    /** Whether some scoop other than the glass bottle lists the recipe, so scoops decide who takes it out. */
    public boolean isScooped(String recipe) {
        return scoops.values().stream().anyMatch(scoop -> !BrewScoop.DEFAULT.equals(scoop.name()) && scoop.allows(recipe));
    }

    /** Whether a glass bottle may take out the recipe: when no scoop lists it, or {@value BrewScoop#DEFAULT} does. */
    public boolean bottleAllowed(String recipe) {
        return !isScooped(recipe) || get(BrewScoop.DEFAULT).map(bottle -> bottle.allows(recipe)).orElse(false);
    }
}
