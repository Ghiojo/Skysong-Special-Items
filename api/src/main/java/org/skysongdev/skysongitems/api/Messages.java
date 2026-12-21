package org.skysongdev.skysongitems.api;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * The messages SkysongItems shows players, from its messages.yml. Each message has a list
 * of lines, one of which is picked at random every time it is used, and is shown either
 * in the chat or just above the hotbar, as the file sets it. Other Skysong plugins can use
 * the same messages, so players see the same text.
 *
 * <p>Lines are MiniMessage, so placeholders such as {@code <item>} are filled in with
 * {@link TagResolver}s, for example {@code Placeholder.component("item", name)}.
 *
 * @since 1.28.0
 */
@ApiStatus.NonExtendable
public interface Messages {
    /** The keys of every message, such as {@code material-denied}. Immutable. */
    @NotNull Set<String> keys();

    /**
     * One of the message's lines, picked at random, with the placeholders filled in.
     *
     * @throws IllegalArgumentException when no message has this key
     */
    @NotNull Component line(@NotNull String key, @NotNull TagResolver... placeholders);

    /**
     * Shows one of the message's lines, picked at random, in the chat or above the hotbar
     * as messages.yml sets it.
     *
     * @throws IllegalArgumentException when no message has this key
     */
    void send(@NotNull Audience audience, @NotNull String key, @NotNull TagResolver... placeholders);
}
