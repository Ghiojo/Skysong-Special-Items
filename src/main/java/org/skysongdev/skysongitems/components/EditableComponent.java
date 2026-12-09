package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;

/**
 * One vanilla item component that {@code /si component} can edit, such as
 * {@code max_stack_size}. It reads a value as staff type it, puts it on an item, and writes
 * it back as text in the same form, so what {@code /si component view} shows can be typed
 * again.
 *
 * @param <T> the value Paper stores for the component
 */
public abstract class EditableComponent<T> {
    private final String id;
    private final DataComponentType type;
    private final String usage;

    /**
     * @param id    the id staff type, the component's vanilla name, such as {@code max_stack_size}
     * @param type  the Paper component type
     * @param usage what the value looks like, such as {@code <1-99>}
     */
    protected EditableComponent(String id, DataComponentType type, String usage) {
        this.id = id;
        this.type = type;
        this.usage = usage;
    }

    /** The id staff type, such as {@code max_stack_size}. */
    public final String name() {
        return id;
    }

    public final DataComponentType type() {
        return type;
    }

    /** What the value looks like, such as {@code <1-99>}; empty for a component that takes none. */
    public final String usage() {
        return usage;
    }

    /**
     * Reads a value as typed.
     *
     * @param words the words typed after the component's id
     * @throws InvalidComponentValue when the words aren't a value of this component
     */
    public abstract T parse(List<String> words);

    /** The value as text in the form {@link #parse} reads. */
    public abstract String describe(T value);

    /** Puts the value on the item. */
    protected abstract void write(ItemStack item, T value);

    /** The value on the item, empty when it has none. */
    protected abstract Optional<T> read(ItemStack item);

    /** Words to offer for the next word of a value, given the words typed so far. */
    public List<String> suggestions(List<String> typed) {
        return List.of();
    }

    /**
     * Reads the typed value and puts it on the item.
     *
     * @return a note for staff about anything else the change did, empty when there is none
     * @throws InvalidComponentValue when the words aren't a value of this component
     */
    public final Optional<String> set(ItemStack item, List<String> words) {
        write(item, keepingWhatTheItemHas(item, parse(words)));
        return afterSet(item);
    }

    /**
     * The typed value with anything of the item's current value that typing it doesn't
     * replace, such as a component's list entries. The typed value as it is by default.
     */
    protected T keepingWhatTheItemHas(ItemStack item, T typed) {
        return typed;
    }

    /** Anything else a change needs once the value is on the item, with a note saying what was done. */
    protected Optional<String> afterSet(ItemStack item) {
        return Optional.empty();
    }

    /** The item's value as text, empty when the item has none. */
    public final Optional<String> describeOn(ItemStack item) {
        return read(item).map(this::describe);
    }

    /**
     * Gives the other item this component as the item has it: the same value, or none when
     * the item has none.
     */
    public final void copy(ItemStack from, ItemStack to) {
        Optional<T> value = read(from);
        if (value.isPresent()) {
            write(to, value.get());
        } else {
            to.unsetData(type);
        }
    }

    /** The message for a value this component doesn't take. */
    protected final InvalidComponentValue invalid() {
        return new InvalidComponentValue(id + " takes " + (usage.isEmpty() ? "no value" : usage));
    }
}
