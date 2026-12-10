package org.skysongdev.skysongitems.api;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A parsed description of a SkysongItems item, which creates items from it as often as
 * needed. A template is read once, from a snapshot of an item
 * ({@link ItemTemplates#snapshot(ItemStack)}) or from a template file, and each
 * {@link #create()} builds a new item from it, so a plugin can parse at load time and
 * generate at use time.
 *
 * <p>A template holds only what SkysongItems stores: the material, the stored name and
 * physical description, the deleted lines, the traits text, the item model, the
 * registered tags with their values, the custom model data, and its timers as spans (see
 * {@link #timers()}). Anything else an item
 * carried, such as enchantments or durability, is not part of it.
 *
 * <p>A template keeps the values it was read with, so it is not affected by later changes
 * to the item or file it came from. Tags are the one exception: only tags that are
 * registered are written, both when the template is read and when it creates an item, so a
 * tag that a {@code /si reload} takes out of the config stops being written.
 *
 * <p>SkysongItems implements this interface; other plugins must not.
 */
@ApiStatus.NonExtendable
public interface ItemTemplate {
    /**
     * A new item built from this template, like {@code /si loaditem} builds a saved one.
     *
     * @return a new item, never the same one twice
     * @throws IllegalStateException when called off the server's main thread
     */
    @NotNull ItemStack create();

    /**
     * The timers every item {@link #create()} makes starts with, each counted from when
     * that item is made: a template read from an item keeps each of its timers' original
     * time, not the time it had left. Immutable.
     *
     * @since 1.12.0
     */
    @NotNull List<TemplateTimer> timers();

    /**
     * The vanilla components every item {@link #create()} makes is given, id to value as
     * {@link ItemComponents#get} gives it ({@value ItemComponents#REMOVED} for one taken off).
     * Empty when the saved item changes none. Immutable.
     *
     * @since 1.23.0
     */
    @NotNull Map<String, String> components();

    /**
     * The CraftEngine id, such as a furniture's, that every item {@link #create()} makes
     * carries while CraftEngine is installed, as {@code /si furniture} sets it, for example
     * {@code skysong:oak_table}. Empty when the saved item has none.
     *
     * @since 1.26.0
     */
    @NotNull Optional<String> furnitureId();
}
