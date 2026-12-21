package org.skysongdev.skysongitems.messages;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.skysongdev.skysongitems.utils.Constants;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import java.util.random.RandomGenerator;

/**
 * The messages SkysongItems shows players, read from messages.yml. Each message has a
 * display and a list of lines, one of which is picked at random each time it is shown;
 * a message written as a single string is one line shown in chat. Every line may use
 * {@code <prefix>} for SkysongItems' chat prefix.
 * A message, or part of one, missing from the server's file uses the bundled text, so
 * the file never has to be edited by hand to pick up new messages.
 */
public final class MessageFile {
    /** The file's name, in the plugin's data folder and in the jar. */
    public static final String FILE_NAME = "messages.yml";
    private static final String DISPLAY = "display";
    private static final String LINES = "lines";
    /** The placeholder every line may use for SkysongItems' chat prefix. */
    private static final String PREFIX = "prefix";

    private final Map<String, Message> messages;
    private final RandomGenerator random;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    private MessageFile(Map<String, Message> messages, RandomGenerator random) {
        this.messages = messages;
        this.random = random;
    }

    /**
     * Reads the server's messages.yml over the bundled one.
     *
     * @param file    the server's messages.yml; a missing file means every message is the bundled one
     * @param bundled the messages.yml shipped in the jar
     * @param logger  where to report values that can't be read
     * @param random  picks the line shown each time
     */
    public static MessageFile load(File file, InputStream bundled, Logger logger, RandomGenerator random) {
        YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(bundled, StandardCharsets.UTF_8));
        YamlConfiguration yaml = file.isFile() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        yaml.setDefaults(defaults);
        Set<String> keys = new LinkedHashSet<>(defaults.getKeys(false));
        keys.addAll(yaml.getKeys(false));
        Map<String, Message> messages = new LinkedHashMap<>();
        for (String key : keys) {
            readMessage(yaml, key, logger).ifPresent(message -> messages.put(key, message));
        }
        return new MessageFile(Map.copyOf(messages), random);
    }

    private static Optional<Message> readMessage(YamlConfiguration yaml, String key, Logger logger) {
        if (yaml.isString(key)) {
            return Optional.of(new Message(MessageDisplay.CHAT, List.of(yaml.getString(key))));
        }
        List<String> lines = yaml.isString(key + "." + LINES)
                ? List.of(yaml.getString(key + "." + LINES))
                : yaml.getStringList(key + "." + LINES);
        if (lines.isEmpty()) {
            logger.warning(FILE_NAME + ": " + key + " has no lines, so it is left out.");
            return Optional.empty();
        }
        // getString with a fallback would skip the bundled defaults, so the fallback comes after.
        String displayName = Objects.requireNonNullElse(yaml.getString(key + "." + DISPLAY), MessageDisplay.CHAT.name());
        MessageDisplay display = MessageDisplay.parse(displayName).orElseGet(() -> {
            logger.warning(FILE_NAME + ": " + key + " has display '" + displayName + "'; use actionbar or chat. Showing it in chat.");
            return MessageDisplay.CHAT;
        });
        return Optional.of(new Message(display, List.copyOf(lines)));
    }

    /** The keys of every message, the bundled ones and any the server's file adds. */
    public Set<String> keys() {
        return messages.keySet();
    }

    /**
     * One of the message's lines, picked at random, with these placeholders filled in.
     *
     * @throws IllegalArgumentException when no message has this key
     */
    public Component line(String key, TagResolver... placeholders) {
        List<String> lines = message(key).lines();
        String line = lines.get(random.nextInt(lines.size()));
        return miniMessage.deserialize(line, TagResolver.resolver(TagResolver.resolver(placeholders),
                Placeholder.parsed(PREFIX, Constants.pluginTag)));
    }

    /**
     * Shows one of the message's lines, picked at random, where the message is set to show.
     *
     * @throws IllegalArgumentException when no message has this key
     */
    public void send(Audience audience, String key, TagResolver... placeholders) {
        message(key).display().show(audience, line(key, placeholders));
    }

    private Message message(String key) {
        Message message = messages.get(key);
        if (message == null) {
            throw new IllegalArgumentException("No message " + key + " in " + FILE_NAME);
        }
        return message;
    }

    private record Message(MessageDisplay display, List<String> lines) {
    }
}
