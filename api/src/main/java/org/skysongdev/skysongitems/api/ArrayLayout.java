package org.skysongdev.skysongitems.api;

/**
 * How lore shows the values of an array tag, like {@code arrays:} in config.yml. An empty
 * array counts as no value.
 *
 * @see TraitDefinition#arrays(ArrayLayout)
 * @since 1.31.0
 */
public enum ArrayLayout {
    /** Every value in its place, joined by the array separator, like {@code joined}. */
    JOINED,
    /** The printable line, or the trait's entry in a list, once for each value, like {@code entries}. */
    ENTRIES,
    /** The line or entry once without the array, then a sub-line for each value, like {@code sublist}. */
    SUBLIST
}
