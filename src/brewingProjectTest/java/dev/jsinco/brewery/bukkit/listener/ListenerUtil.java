package dev.jsinco.brewery.bukkit.listener;

import dev.jsinco.brewery.api.structure.SinglePositionStructure;

import java.util.ArrayList;
import java.util.List;

/**
 * Stands in for TheBrewingProject's own ListenerUtil, which it doesn't publish, recording
 * the structures removed through it.
 */
public final class ListenerUtil {
    private static final List<SinglePositionStructure> REMOVED = new ArrayList<>();

    private ListenerUtil() {
    }

    public static void removeActiveSinglePositionStructure(SinglePositionStructure structure) {
        REMOVED.add(structure);
    }

    /** The structures removed so far, oldest first. */
    public static List<SinglePositionStructure> removed() {
        return List.copyOf(REMOVED);
    }

    /** Forgets the structures removed so far. */
    public static void clear() {
        REMOVED.clear();
    }
}
