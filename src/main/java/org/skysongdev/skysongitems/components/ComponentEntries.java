package org.skysongdev.skysongitems.components;

import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * A component with a list part edited one entry at a time, such as a consumable's effects or
 * a tool's rules, through {@code /si component entry}.
 */
public interface ComponentEntries {
    /** What the entries are called in a saved item, such as {@code effects}. */
    String entryListName();

    /** What an entry looks like as typed. */
    String entryUsage();

    /** The item's entries as text, in order, in the form {@link #addEntry} reads. */
    List<String> entries(ItemStack item);

    /**
     * Adds an entry at the end, giving the item the component with its defaults first when it has none.
     *
     * @throws InvalidComponentValue when the words aren't an entry
     */
    void addEntry(ItemStack item, List<String> words);

    /** Removes every entry, keeping the component's other values. Does nothing when the item doesn't have it. */
    void clearEntries(ItemStack item);

    /**
     * Removes an entry.
     *
     * @param number the entry's number as {@link #entries} lists them, counted from 1
     * @throws InvalidComponentValue when the item has no entry with that number
     */
    void removeEntry(ItemStack item, int number);

    /** Words to offer for the next word of an entry, given the words typed so far. */
    List<String> entrySuggestions(List<String> typed);
}
