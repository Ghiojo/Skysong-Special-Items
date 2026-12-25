package org.skysongdev.skysongitems.api;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Objects;

/**
 * Where a plugin's own lore lines go on an item, see {@link ItemLore}: right above or
 * below one of the item's {@link LoreSection}s, right after all its lore lines, or after its
 * trait lines. The lines are drawn as a paragraph of their own, with a blank line between
 * them and their neighbours.
 *
 * @since 1.17.0
 */
public final class ExtraLorePosition {
    private static final ExtraLorePosition AFTER_TRAITS = new ExtraLorePosition(null, false, false);
    private static final ExtraLorePosition AFTER_LORE = new ExtraLorePosition(null, false, true);

    private final LoreSection section;
    private final boolean above;
    private final boolean afterLore;

    private ExtraLorePosition(@Nullable LoreSection section, boolean above, boolean afterLore) {
        this.section = section;
        this.above = above;
        this.afterLore = afterLore;
    }

    /** Right above the section, even when the item hides it. */
    public static @NotNull ExtraLorePosition above(@NotNull LoreSection section) {
        return new ExtraLorePosition(Objects.requireNonNull(section, "section"), true, false);
    }

    /** Right below the section, even when the item hides it. */
    public static @NotNull ExtraLorePosition below(@NotNull LoreSection section) {
        return new ExtraLorePosition(Objects.requireNonNull(section, "section"), false, false);
    }

    /** At the end of the lore, after the trait lines. */
    public static @NotNull ExtraLorePosition afterTraits() {
        return AFTER_TRAITS;
    }

    /**
     * Right after all the lore lines, where printable trait lines such as charges and HP
     * are drawn, before anything placed {@link #afterTraits() after the traits}.
     *
     * @since 1.31.0
     */
    public static @NotNull ExtraLorePosition afterLore() {
        return AFTER_LORE;
    }

    /** The section the lines sit next to; null after the lore or the traits. */
    public @Nullable LoreSection section() {
        return section;
    }

    /** Whether the lines sit above their section rather than below it; false after the traits. */
    public boolean isAbove() {
        return above;
    }

    /** Whether the lines go at the end of the lore, after the trait lines. */
    public boolean isAfterTraits() {
        return section == null && !afterLore;
    }

    /**
     * Whether the lines go right after all the lore lines.
     *
     * @since 1.31.0
     */
    public boolean isAfterLore() {
        return afterLore;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ExtraLorePosition position && section == position.section && above == position.above
                && afterLore == position.afterLore;
    }

    @Override
    public int hashCode() {
        return Objects.hash(section, above, afterLore);
    }

    @Override
    public String toString() {
        if (afterLore) {
            return "after lore";
        }
        if (isAfterTraits()) {
            return "after traits";
        }
        return (above ? "above " : "below ") + section.name().toLowerCase(Locale.ROOT);
    }
}
