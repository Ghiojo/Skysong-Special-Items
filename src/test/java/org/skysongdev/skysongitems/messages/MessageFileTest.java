package org.skysongdev.skysongitems.messages;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests reading messages.yml over the bundled file and showing its messages. */
class MessageFileTest extends MockBukkitTest {
    private static final String BUNDLED = """
            denied:
              display: actionbar
              lines:
                - "<red>Not yet"
            welcome:
              display: chat
              lines:
                - "Hello <name>"
            """;

    @TempDir
    Path folder;

    private MessageFile load(String serverFile) throws IOException {
        File file = folder.resolve(MessageFile.FILE_NAME).toFile();
        if (serverFile != null) {
            Files.writeString(file.toPath(), serverFile);
        }
        InputStream bundled = new ByteArrayInputStream(BUNDLED.getBytes(StandardCharsets.UTF_8));
        return MessageFile.load(file, bundled, Logger.getAnonymousLogger(), new Random(7));
    }

    private static String plain(Component line) {
        return PlainTextComponentSerializer.plainText().serialize(line);
    }

    @Test
    void aMessageWrittenAsOneStringIsOneChatLineWithThePrefix() throws IOException {
        MessageFile messages = load("""
                denied: '<prefix>Not <name>'
                """);
        PlayerMock player = server.addPlayer();

        messages.send(player, "denied", Placeholder.unparsed("name", "yet"));

        assertEquals("[SkysongItems] Not yet", plain(player.nextComponentMessage()));
        assertNull(player.nextActionBar());
    }

    @Test
    void eachLineOfTheListGetsPicked() throws IOException {
        MessageFile messages = load("""
                denied:
                  lines:
                    - "First"
                    - "Second"
                    - "Third"
                """);
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < 60; i++) {
            seen.add(plain(messages.line("denied")));
        }

        assertEquals(Set.of("First", "Second", "Third"), seen);
    }

    @Test
    void anActionbarMessageShowsAboveTheHotbar() throws IOException {
        PlayerMock player = server.addPlayer();

        load(null).send(player, "denied");

        assertEquals("Not yet", plain(player.nextActionBar()));
        assertNull(player.nextComponentMessage());
    }

    @Test
    void aChatMessageGoesToChatWithItsPlaceholders() throws IOException {
        PlayerMock player = server.addPlayer();

        load(null).send(player, "welcome", Placeholder.unparsed("name", "Agustin"));

        assertEquals("Hello Agustin", plain(player.nextComponentMessage()));
        assertNull(player.nextActionBar());
    }

    @Test
    void whatTheServerFileLeavesOutComesFromTheBundledFile() throws IOException {
        PlayerMock player = server.addPlayer();
        MessageFile messages = load("""
                denied:
                  lines:
                    - "Come back later"
                """);

        messages.send(player, "denied");

        assertEquals("Come back later", plain(player.nextActionBar()));
        assertEquals("Hello Agustin", plain(messages.line("welcome", Placeholder.unparsed("name", "Agustin"))));
    }

    @Test
    void anUnknownKeyIsRefused() throws IOException {
        MessageFile messages = load(null);

        assertThrows(IllegalArgumentException.class, () -> messages.line("missing"));
    }
}
