package org.skysongdev.skysongitems.apiimpl;

import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.BrewResults;

import java.util.List;
import java.util.Objects;

/** The clean brew results as {@code config.yml} last loaded them, saving every change to it. */
final class BrewResultsImpl implements BrewResults {
    @Override
    public @NotNull List<String> clean() {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().getCleanBrewResults().all();
    }

    @Override
    public boolean isClean(@NotNull String id) {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().getCleanBrewResults().isClean(Objects.requireNonNull(id, "id"));
    }

    @Override
    public boolean setClean(@NotNull String id, boolean clean) {
        StoredValues.requireMainThread();
        return SkysongItems.getPlugin().setCleanBrewResult(Objects.requireNonNull(id, "id"), clean);
    }
}
