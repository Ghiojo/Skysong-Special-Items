package org.skysongdev.skysongitems.api;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reads and writes the vanilla item components staff edit with {@code /si component}, such as
 * {@code max_stack_size}, {@code swing_animation} or {@code consumable}. Values are read and
 * written as staff type them, for example {@code "stab 8"} for {@code swing_animation}, and are
 * checked the way the command checks them. Ids are the ones {@code /si component list} shows,
 * case ignored.
 *
 * <p>A component an item hasn't changed uses its material's default. A changed one is either
 * set to a value or removed, which reads as {@value #REMOVED}.
 *
 * <p>Writes change the item in place, even when it is a stack. Through {@link SkysongItemsApi}
 * they only accept SkysongItems items and fire an
 * {@link org.skysongdev.skysongitems.api.event.ItemComponentChangeEvent} for each component
 * that changed; through {@link SkysongItemsApi#detached()} they accept any item and fire nothing.
 *
 * <p>Plugins that only read a component can also use Paper's typed API, such as
 * {@code item.getData(DataComponentTypes.MAX_STACK_SIZE)}.
 *
 * <p>Must be called on the server's main thread, and throws {@link IllegalStateException} otherwise.
 *
 * @since 1.23.0
 */
@ApiStatus.NonExtendable
public interface ItemComponents {
    /** What {@link #get} and {@link #changed} give for a component taken off an item. */
    String REMOVED = "removed";

    /** The ids of every editable component, in the order {@code /si component list} shows them. */
    @NotNull List<String> ids();

    /**
     * The component's value on the item as {@code /si component view} shows it, {@value #REMOVED}
     * when it was taken off, and empty when the item uses its material's default.
     *
     * @throws IllegalArgumentException when there is no editable component with this id
     */
    @NotNull Optional<String> get(@Nullable ItemStack item, @NotNull String componentId);

    /** Every component the item changed from its material's default, id to value as {@link #get} gives it. */
    @NotNull Map<String, String> changed(@Nullable ItemStack item);

    /**
     * Sets the component, like {@code /si component set}. Setting {@code food} also gives an item
     * without {@code consumable} the default one, as the command does.
     *
     * @param holder the player holding the item, named in the change event; may be null
     * @param value  the value as staff type it, such as {@code "stab 8"}; empty for a component
     *               that takes no value
     * @throws IllegalArgumentException when the item is null or air (or not a SkysongItems item,
     *                                  except detached), the id is unknown or the value isn't one
     */
    void set(@Nullable Player holder, @NotNull ItemStack item, @NotNull String componentId, @NotNull String value);

    /** Same as {@link #set(Player, ItemStack, String, String)} with no holder. */
    default void set(@NotNull ItemStack item, @NotNull String componentId, @NotNull String value) {
        set(null, item, componentId, value);
    }

    /**
     * Puts the component back to the material's default, like {@code /si component reset}.
     *
     * @throws IllegalArgumentException as {@link #set(Player, ItemStack, String, String)} does
     */
    void reset(@Nullable Player holder, @NotNull ItemStack item, @NotNull String componentId);

    /** Same as {@link #reset(Player, ItemStack, String)} with no holder. */
    default void reset(@NotNull ItemStack item, @NotNull String componentId) {
        reset(null, item, componentId);
    }

    /**
     * Takes the component off the item, even one its material has by default, like
     * {@code /si component remove}.
     *
     * @throws IllegalArgumentException as {@link #set(Player, ItemStack, String, String)} does
     */
    void remove(@Nullable Player holder, @NotNull ItemStack item, @NotNull String componentId);

    /** Same as {@link #remove(Player, ItemStack, String)} with no holder. */
    default void remove(@NotNull ItemStack item, @NotNull String componentId) {
        remove(null, item, componentId);
    }

    /**
     * The list part of a component on the item, such as a {@code consumable}'s effects or a
     * {@code tool}'s rules, each as {@code /si component entry list} shows it.
     *
     * @throws IllegalArgumentException when the id is unknown or the component has no list part
     */
    @NotNull List<String> entries(@Nullable ItemStack item, @NotNull String componentId);

    /**
     * Adds an entry at the end of a component's list, like {@code /si component entry add},
     * giving the item the component with its defaults first when it has none.
     *
     * @param entry the entry as staff type it, such as {@code "apply speed 30 1 chance=1"}
     * @throws IllegalArgumentException as {@link #set(Player, ItemStack, String, String)} does, or
     *                                  when the component has no list part
     */
    void addEntry(@Nullable Player holder, @NotNull ItemStack item, @NotNull String componentId, @NotNull String entry);

    /** Same as {@link #addEntry(Player, ItemStack, String, String)} with no holder. */
    default void addEntry(@NotNull ItemStack item, @NotNull String componentId, @NotNull String entry) {
        addEntry(null, item, componentId, entry);
    }

    /**
     * Removes an entry from a component's list, like {@code /si component entry remove}.
     *
     * @param number the entry's number in {@link #entries}, counted from 1
     * @throws IllegalArgumentException as {@link #addEntry(Player, ItemStack, String, String)} does,
     *                                  or when there is no entry with this number
     */
    void removeEntry(@Nullable Player holder, @NotNull ItemStack item, @NotNull String componentId, int number);

    /** Same as {@link #removeEntry(Player, ItemStack, String, int)} with no holder. */
    default void removeEntry(@NotNull ItemStack item, @NotNull String componentId, int number) {
        removeEntry(null, item, componentId, number);
    }
}
