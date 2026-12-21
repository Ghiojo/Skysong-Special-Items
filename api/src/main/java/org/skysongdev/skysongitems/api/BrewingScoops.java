package org.skysongdev.skysongitems.api;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * The scoops that take brews out of TheBrewingProject cauldrons, as {@code /si scoop} and
 * {@code config.yml} set them. Changes are saved to {@code config.yml} and take effect at
 * once. Works without TheBrewingProject installed, though scoops then do nothing.
 *
 * <p>Must be called on the server's main thread, and throws {@link IllegalStateException} otherwise.
 *
 * @since 1.29.0
 */
@ApiStatus.NonExtendable
public interface BrewingScoops {
    /** Every scoop, by name in alphabetical order. Immutable. */
    @NotNull List<BrewScoop> all();

    /** The scoop with this name, or empty when there is none. */
    @NotNull Optional<BrewScoop> get(@NotNull String name);

    /** Adds the scoop, or replaces the one with its name, and saves {@code config.yml}. */
    void put(@NotNull BrewScoop scoop);

    /**
     * Removes the scoop with this name and saves {@code config.yml}.
     *
     * @return whether there was one
     */
    boolean remove(@NotNull String name);

    /**
     * The scoops that list this recipe, by name, the glass bottle's {@value BrewScoop#DEFAULT}
     * included. Empty means the recipe is taken out with a glass bottle, as without scoops.
     */
    @NotNull List<BrewScoop> forRecipe(@NotNull String recipe);

    /** Whether a glass bottle may take out this recipe: when no scoop lists it, or {@value BrewScoop#DEFAULT} does. */
    boolean bottleAllowed(@NotNull String recipe);
}
