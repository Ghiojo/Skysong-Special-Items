package org.skysongdev.skysongitems.apiimpl;

import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.api.BrewingScoops;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** The plugin's scoops as {@code config.yml} last loaded them, saving every change to it. */
final class BrewingScoopsImpl implements BrewingScoops {
    @Override
    public @NotNull List<BrewScoop> all() {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().getScoops().all();
    }

    @Override
    public @NotNull Optional<BrewScoop> get(@NotNull String name) {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().getScoops().get(Objects.requireNonNull(name, "name"));
    }

    @Override
    public void put(@NotNull BrewScoop scoop) {
        StoredValues.requireMainThread();
        SkysongItems.getPlugin().putScoop(Objects.requireNonNull(scoop, "scoop"));
    }

    @Override
    public boolean remove(@NotNull String name) {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().removeScoop(Objects.requireNonNull(name, "name"));
    }

    @Override
    public @NotNull List<BrewScoop> forRecipe(@NotNull String recipe) {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().getScoops().forRecipe(Objects.requireNonNull(recipe, "recipe"));
    }

    @Override
    public boolean bottleAllowed(@NotNull String recipe) {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().getScoops().bottleAllowed(Objects.requireNonNull(recipe, "recipe"));
    }
}
