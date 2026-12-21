package org.skysongdev.skysongitems.apiimpl;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.Messages;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.messages.MessageFile;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link Messages}, the API form of messages.yml. */
class MessagesApiTest extends MockBukkitTest {
    @Test
    void thePluginCreatesMessagesYmlWithTheBundledMessages() {
        SkysongItems plugin = loadTestPlugin();

        assertTrue(new File(plugin.getDataFolder(), MessageFile.FILE_NAME).isFile());
        assertTrue(SkysongItemsApi.get().messages().keys().contains("material-denied"));
    }

    @Test
    void theApiFollowsAReload() throws IOException {
        SkysongItems plugin = loadTestPlugin();
        Files.writeString(new File(plugin.getDataFolder(), MessageFile.FILE_NAME).toPath(), """
                material-denied:
                  lines:
                    - "Not skilled enough"
                """);

        plugin.reloadMessages();

        assertEquals("Not skilled enough", PlainTextComponentSerializer.plainText()
                .serialize(SkysongItemsApi.get().messages().line("material-denied")));
    }
}
