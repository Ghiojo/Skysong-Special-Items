package org.skysongdev.skysongitems.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * Fired after one of an item's editable vanilla components changed, through
 * {@code /si component} or the API (not through {@code detached()}). See
 * {@link org.skysongdev.skysongitems.api.ItemComponents}.
 *
 * <p>Fired on the server's main thread, once for each component whose value or list entries are
 * different afterwards: setting {@code food} on an item without {@code consumable} fires one for
 * each. Items created from a saved item and transforms fire none. Not cancellable: the change has
 * already happened.
 *
 * @since 1.23.0
 */
public final class ItemComponentChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player holder;
    private final ItemStack item;
    private final String componentId;
    private final Value oldValue;
    private final Value newValue;
    private final ItemChangeCause cause;

    /**
     * A component as an item has it.
     *
     * @param text    the value as {@code /si component view} shows it, or {@code removed}
     * @param entries its list entries, such as a consumable's effects; empty for none
     */
    public record Value(@NotNull String text, @NotNull List<String> entries) {
        public Value {
            Objects.requireNonNull(text, "text");
            entries = List.copyOf(entries);
        }
    }

    /**
     * @param holder      the player holding the item, or null when unknown
     * @param item        the item after the change; the event keeps its own copy
     * @param componentId the component's id, such as {@code max_stack_size}
     * @param oldValue    the component before the change, null when it was the material's default
     * @param newValue    the component after the change, null when it is the material's default
     * @param cause       what changed it
     */
    public ItemComponentChangeEvent(@Nullable Player holder, @NotNull ItemStack item, @NotNull String componentId,
                                    @Nullable Value oldValue, @Nullable Value newValue, @NotNull ItemChangeCause cause) {
        this.holder = holder;
        this.item = item.clone();
        this.componentId = Objects.requireNonNull(componentId, "componentId");
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.cause = Objects.requireNonNull(cause, "cause");
    }

    /** The player holding the item, or null when the change didn't name one. */
    public @Nullable Player getHolder() {
        return holder;
    }

    /** A copy of the item after the change. Changing it doesn't change the real item. */
    public @NotNull ItemStack getItem() {
        return item.clone();
    }

    /** The id of the component that changed, such as {@code max_stack_size}. */
    public @NotNull String getComponentId() {
        return componentId;
    }

    /** The component before the change, null when the item used its material's default. */
    public @Nullable Value getOldValue() {
        return oldValue;
    }

    /** The component after the change, null when the item uses its material's default. */
    public @Nullable Value getNewValue() {
        return newValue;
    }

    /** What changed the component. */
    public @NotNull ItemChangeCause getCause() {
        return cause;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /** The handlers of this event, as every Bukkit event needs. */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
