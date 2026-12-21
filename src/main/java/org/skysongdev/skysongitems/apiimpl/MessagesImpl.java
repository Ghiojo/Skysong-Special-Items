package org.skysongdev.skysongitems.apiimpl;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.Messages;

import java.util.Set;

/** Reads the plugin's messages.yml as last loaded, so it follows {@code /si reload}. */
final class MessagesImpl implements Messages {
    @Override
    public @NotNull Set<String> keys() {
        return SkysongItems.getPlugin().getMessages().keys();
    }

    @Override
    public @NotNull Component line(@NotNull String key, @NotNull TagResolver... placeholders) {
        return SkysongItems.getPlugin().getMessages().line(key, placeholders);
    }

    @Override
    public void send(@NotNull Audience audience, @NotNull String key, @NotNull TagResolver... placeholders) {
        SkysongItems.getPlugin().getMessages().send(audience, key, placeholders);
    }
}
