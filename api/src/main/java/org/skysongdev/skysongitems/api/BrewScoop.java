package org.skysongdev.skysongitems.api;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * A scoop that takes brews out of TheBrewingProject cauldrons, as {@code config.yml} sets
 * it under {@code brewing.scoops.<name>}. A recipe that no scoop lists is taken out with a
 * glass bottle, as TheBrewingProject does on its own; a recipe that scoops list is taken
 * out with those scoops only. The scoop named {@value #DEFAULT} is the glass bottle: it
 * lists the recipes a bottle may still take out next to other scoops.
 *
 * @param name       the scoop's name, lowercase, such as {@code ladle}
 * @param item       what the player holds: {@value #HAND} for an empty main hand,
 *                   {@code minecraft:<material>} for a vanilla item (not a SkysongItems one),
 *                   or {@code skysong:<material_id>} for a SkysongItems item; ignored for
 *                   {@value #DEFAULT}
 * @param recipes    the TheBrewingProject recipe ids it may take out; empty takes out nothing
 * @param permission the permission a player needs to use it, or null for none
 * @param wear       how it wears down with each use, or null when it never does
 * @since 1.29.0
 */
public record BrewScoop(@NotNull String name, @NotNull String item, @NotNull Set<String> recipes,
                        @Nullable String permission, @Nullable Wear wear) {
    /** The name of the scoop that stands for the glass bottle. */
    public static final String DEFAULT = "default";
    /** The {@link #item()} of a scoop used with an empty main hand. */
    public static final String HAND = "hand";

    public BrewScoop {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(item, "item");
        if (name.isBlank() || !name.equals(name.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("A scoop's name must be lowercase and not blank: " + name);
        }
        recipes = Set.copyOf(recipes);
    }

    /** Whether this scoop may take out the recipe. */
    public boolean allows(@NotNull String recipe) {
        return recipes.contains(recipe);
    }

    /**
     * How a scoop wears down: each use takes {@code cost} off the item's HP or charges.
     * A scoop with too little left refuses; at 0 it is used up when {@code consumeWhenEmpty}
     * is true, and otherwise stays until restored. A scoop item without that HP or those
     * charges doesn't wear.
     *
     * @param uses             what each use takes off
     * @param cost             how much each use takes off, at least 1
     * @param consumeWhenEmpty whether the scoop is used up once it reaches 0
     */
    public record Wear(@NotNull Meter uses, int cost, boolean consumeWhenEmpty) {
        public Wear {
            Objects.requireNonNull(uses, "uses");
            if (cost < 1) {
                throw new IllegalArgumentException("A scoop's wear cost must be at least 1: " + cost);
            }
        }
    }

    /** What a scoop's {@link Wear} takes off. */
    public enum Meter {
        /** The item's HP, as {@code /si hp} sets it. */
        HP,
        /** The item's charges, as {@code /si charges} sets them. */
        CHARGES
    }
}
