package org.skysongdev.skysongitems.messages;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import java.util.Locale;
import java.util.Optional;

/** Where a message from messages.yml is shown. */
public enum MessageDisplay {
    /** Just above the hotbar. */
    ACTIONBAR {
        @Override
        void show(Audience audience, Component line) {
            audience.sendActionBar(line);
        }
    },
    /** In the chat. */
    CHAT {
        @Override
        void show(Audience audience, Component line) {
            audience.sendMessage(line);
        }
    };

    abstract void show(Audience audience, Component line);

    /** The display a {@code display:} value names, ignoring case, or empty for an unknown one. */
    static Optional<MessageDisplay> parse(String name) {
        for (MessageDisplay display : values()) {
            if (display.name().equals(name.toUpperCase(Locale.ROOT))) {
                return Optional.of(display);
            }
        }
        return Optional.empty();
    }
}
