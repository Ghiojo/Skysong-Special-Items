package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A component whose value has a list of entries next to its other values. Setting the value
 * keeps the item's entries; the entries are edited through {@link ComponentEntries}.
 *
 * @param <T> the value Paper stores
 * @param <E> one entry
 */
public abstract class EntriesComponent<T, E> extends ValuedComponent<T> implements ComponentEntries {
    private final String entryListName;
    private final String entryUsage;

    /**
     * @param entryListName what the entries are called in a saved item, such as {@code effects}
     * @param entryUsage    what an entry looks like as typed
     */
    protected EntriesComponent(String id, DataComponentType.Valued<T> type, String usage, String entryListName,
                               String entryUsage) {
        super(id, type, usage);
        this.entryListName = entryListName;
        this.entryUsage = entryUsage;
    }

    /** The entries of a value. */
    protected abstract List<E> entriesOf(T value);

    /** The value with its entries replaced. */
    protected abstract T withEntries(T value, List<E> entries);

    /** The component's value with Minecraft's defaults and no entries. */
    protected abstract T defaultValue();

    /** Reads an entry as typed. */
    protected abstract E parseEntry(List<String> words);

    /** An entry as text in the form {@link #parseEntry} reads. */
    protected abstract String describeEntry(E entry);

    @Override
    public final String entryListName() {
        return entryListName;
    }

    @Override
    public final String entryUsage() {
        return entryUsage;
    }

    @Override
    protected final T keepingWhatTheItemHas(ItemStack item, T typed) {
        return read(item).map(current -> withEntries(typed, entriesOf(current))).orElse(typed);
    }

    @Override
    public final List<String> entries(ItemStack item) {
        return read(item).map(value -> entriesOf(value).stream().map(this::describeEntry).toList()).orElse(List.of());
    }

    @Override
    public final void addEntry(ItemStack item, List<String> words) {
        E entry = parseEntry(words);
        T value = current(item);
        List<E> entries = new ArrayList<>(entriesOf(value));
        entries.add(entry);
        write(item, withEntries(value, entries));
    }

    @Override
    public final void clearEntries(ItemStack item) {
        read(item).ifPresent(value -> write(item, withEntries(value, List.of())));
    }

    @Override
    public final void removeEntry(ItemStack item, int number) {
        Optional<T> value = read(item);
        List<E> entries = new ArrayList<>(value.map(this::entriesOf).orElse(List.of()));
        if (number < 1 || number > entries.size()) {
            throw new InvalidComponentValue(name() + " has no entry " + number + ".");
        }
        entries.remove(number - 1);
        write(item, withEntries(value.orElseThrow(), entries));
    }

    private T current(ItemStack item) {
        return read(item).orElseGet(this::defaultValue);
    }
}
