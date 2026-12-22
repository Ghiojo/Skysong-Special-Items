package org.skysongdev.skysongitems.api.event;

/**
 * What changed an item, as carried by {@link ItemChargesChangeEvent}, {@link ItemTagChangeEvent}
 * and {@link ItemComponentChangeEvent}.
 */
public enum ItemChangeCause {
    /** A {@code /si} command, such as {@code /si charges set} or {@code /si tag set}. */
    COMMAND,
    /** The item was consumed and its {@code on_consumption} commands took charges off it. */
    CONSUMED,
    /** Another plugin wrote to the item through the SkysongItems API. */
    API,
    /** A timer on the item came due, such as a trait given for 24 hours running out. */
    TIMER,
    /**
     * A scoop wore down taking a brew out of a TheBrewingProject cauldron.
     *
     * @since 1.29.0
     */
    SCOOPED
}
