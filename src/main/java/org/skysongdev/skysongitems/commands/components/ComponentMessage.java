package org.skysongdev.skysongitems.commands.components;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * A messages.yml message that a component edit tells the player, with its placeholders.
 *
 * @param key          the message's key in messages.yml
 * @param placeholders the placeholders its lines may use
 */
record ComponentMessage(String key, TagResolver placeholders) {
    static ComponentMessage of(String key, TagResolver... placeholders) {
        return new ComponentMessage(key, TagResolver.resolver(placeholders));
    }

    /** The {@code <component>} placeholder, the component's id as typed. */
    static TagResolver component(String componentId) {
        return Placeholder.unparsed("component", componentId);
    }

    void sendTo(Audience audience) {
        getPlugin().getMessages().send(audience, key, placeholders);
    }
}
