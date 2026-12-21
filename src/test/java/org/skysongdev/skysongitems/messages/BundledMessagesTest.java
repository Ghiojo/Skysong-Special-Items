package org.skysongdev.skysongitems.messages;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every message the plugin sends has a key in the bundled messages.yml, and every key in it
 * is sent somewhere, checked against the plugin's source code.
 */
class BundledMessagesTest {
    private static final Path SOURCES = Path.of("src/main/java");
    /** A message key sent or read straight away: {@code send(audience, "key"} or {@code line("key"}. */
    private static final Pattern SENT = Pattern.compile("\\.(?:send\\([^,;]+?, |line\\()\"([a-z0-9-]+)\"");
    private static final Pattern LITERAL = Pattern.compile("\"([a-z0-9]+(?:-[a-z0-9]+)+)\"");

    private static Set<String> bundledKeys() throws IOException {
        try (InputStream bundled = Objects.requireNonNull(
                BundledMessagesTest.class.getClassLoader().getResourceAsStream(MessageFile.FILE_NAME))) {
            return YamlConfiguration.loadConfiguration(new InputStreamReader(bundled, StandardCharsets.UTF_8)).getKeys(false);
        }
    }

    private static List<String> sources() throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            return files.filter(file -> file.toString().endsWith(".java")).map(file -> {
                try {
                    return Files.readString(file);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }).toList();
        }
    }

    private static Set<String> matches(Pattern pattern, List<String> sources) {
        Set<String> found = new HashSet<>();
        for (String source : sources) {
            Matcher matcher = pattern.matcher(source);
            while (matcher.find()) {
                found.add(matcher.group(1));
            }
        }
        return found;
    }

    @Test
    void everyMessageSentHasABundledKey() throws IOException {
        Set<String> missing = new TreeSet<>(matches(SENT, sources()));
        missing.removeAll(bundledKeys());

        assertEquals(Set.of(), missing);
    }

    @Test
    void everyBundledKeyIsUsed() throws IOException {
        Set<String> unused = new TreeSet<>(bundledKeys());
        unused.removeAll(matches(LITERAL, sources()));

        assertEquals(Set.of(), unused);
    }
}
