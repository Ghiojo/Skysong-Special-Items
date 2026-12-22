package org.skysongdev.skysongitems.api;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Which Skysong brew results come out of TheBrewingProject clean, as {@code /si brewing meta}
 * and {@code brewing.clean_results} in {@code config.yml} set them. A clean result is a fresh
 * copy of its template, without TheBrewingProject's name, lore, quality or brew data, so it
 * stacks with the same item from anywhere else. Every other Skysong result keeps
 * TheBrewingProject's meta. Ids are the {@code <id>} of {@code skysong:<id>} in a recipe; the
 * {@code skysong:} prefix may be given or left out. Changes are saved to {@code config.yml}
 * and take effect at once.
 *
 * <p>Must be called on the server's main thread, and throws {@link IllegalStateException} otherwise.
 *
 * @since 1.30.0
 */
@ApiStatus.NonExtendable
public interface BrewResults {
    /** The ids of every clean result, without the {@code skysong:} prefix, in alphabetical order. Immutable. */
    @NotNull List<String> clean();

    /** Whether the result with this id comes out clean. */
    boolean isClean(@NotNull String id);

    /**
     * Makes the result with this id come out clean, or keep TheBrewingProject's meta, and
     * saves {@code config.yml}.
     *
     * @return whether this changed anything
     */
    boolean setClean(@NotNull String id, boolean clean);
}
