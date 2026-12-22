package org.skysongdev.skysongitems.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.api.BrewScoop;

import java.util.Objects;

/**
 * Fired when a player takes a brew out of a TheBrewingProject cauldron with a scoop, once
 * the scoop is allowed and TheBrewingProject has worked out the result, but before anything
 * is taken out. Cancelling it leaves the cauldron, the scoop and the player's inventory as
 * they were; the listener that cancels says why if the player should know.
 *
 * <p>Fired on the server's main thread.
 *
 * @since 1.29.0
 */
public final class BrewScoopEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final BrewScoop scoop;
    private final String recipe;
    private ItemStack result;
    private boolean cancelled;

    /**
     * @param player the player scooping
     * @param scoop  the scoop used
     * @param recipe the TheBrewingProject recipe being taken out
     * @param result what the player is given; the event keeps its own copy
     */
    public BrewScoopEvent(@NotNull Player player, @NotNull BrewScoop scoop, @NotNull String recipe, @NotNull ItemStack result) {
        this.player = Objects.requireNonNull(player, "player");
        this.scoop = Objects.requireNonNull(scoop, "scoop");
        this.recipe = Objects.requireNonNull(recipe, "recipe");
        this.result = result.clone();
    }

    /** The player scooping. */
    public @NotNull Player getPlayer() {
        return player;
    }

    /** The scoop used. */
    public @NotNull BrewScoop getScoop() {
        return scoop;
    }

    /** The TheBrewingProject recipe id being taken out. */
    public @NotNull String getRecipe() {
        return recipe;
    }

    /** A copy of what the player is given. */
    public @NotNull ItemStack getResult() {
        return result.clone();
    }

    /** Gives the player this instead. */
    public void setResult(@NotNull ItemStack result) {
        this.result = Objects.requireNonNull(result, "result").clone();
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
