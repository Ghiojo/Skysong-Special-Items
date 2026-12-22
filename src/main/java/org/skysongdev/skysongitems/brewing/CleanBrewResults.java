package org.skysongdev.skysongitems.brewing;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The Skysong brew results that come out of TheBrewingProject clean, listed in
 * {@code config.yml} under {@code brewing.clean_results} by their {@code skysong:<id>}.
 * Any other Skysong result keeps what TheBrewingProject puts on it, such as its quality.
 */
public final class CleanBrewResults {
    /** Where the list lives in {@code config.yml}. */
    public static final String PATH = "brewing.clean_results";
    private static final String NAMESPACE = "skysong:";

    private final Set<String> ids = new TreeSet<>();

    /** Replaces the list with the one in the config. */
    public void load(FileConfiguration config) {
        ids.clear();
        config.getStringList(PATH).forEach(id -> ids.add(normalized(id)));
    }

    /** Every clean result id, without its {@code skysong:} prefix, in alphabetical order. Immutable. */
    public List<String> all() {
        return List.copyOf(ids);
    }

    /** Whether the result with this id, with or without its {@code skysong:} prefix, comes out clean. */
    public boolean isClean(String id) {
        return ids.contains(normalized(id));
    }

    /**
     * Marks the result clean or not and writes the list into the config, which the caller saves.
     *
     * @return whether this changed anything
     */
    public boolean set(String id, boolean clean, FileConfiguration config) {
        String key = normalized(id);
        boolean changed = clean ? ids.add(key) : ids.remove(key);
        config.set(PATH, ids.isEmpty() ? null : new ArrayList<>(ids));
        return changed;
    }

    private static String normalized(String id) {
        return id.startsWith(NAMESPACE) ? id.substring(NAMESPACE.length()) : id;
    }
}
