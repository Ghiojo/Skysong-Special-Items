package org.skysongdev.skysongitems.integration;

import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.testsupport.TaggedItems;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks how TheBrewingProject's lookups of Skysong items behave and what they log. */
class TBPSkysongIntegrationTest extends MockBukkitTest {
    private final TBPSkysongIntegration integration = new TBPSkysongIntegration();
    private final List<LogRecord> logged = new ArrayList<>();
    private final Handler recorder = new Handler() {
        @Override
        public void publish(LogRecord logRecord) {
            logged.add(logRecord);
        }

        @Override
        public void flush() {
            // Nothing is buffered.
        }

        @Override
        public void close() {
            // Nothing to release.
        }
    };
    private SkysongItems plugin;

    @BeforeEach
    void loadPlugin() {
        plugin = loadTestPlugin();
        plugin.getLogger().addHandler(recorder);
    }

    @AfterEach
    void stopRecording() {
        plugin.getLogger().removeHandler(recorder);
    }

    @Test
    void getItemIdGivesTheMaterialIdWithoutLogging() {
        ItemStack hide = TaggedItems.stones(1).with(ItemKeys.MATERIAL_ID, PersistentDataType.STRING, "raw_hide").build();

        assertEquals("raw_hide", integration.getItemId(hide));
        assertTrue(logged.isEmpty());
    }

    @Test
    void getItemIdIsNullForAnItemWithoutMaterialId() {
        assertNull(integration.getItemId(TaggedItems.stones(1).build()));
    }

    @Test
    void anIdWithAnItemFileIsAnIngredient() throws IOException {
        File brewing = new File(plugin.getDataFolder(), "brewing");
        Files.createDirectories(brewing.toPath());
        Files.writeString(new File(brewing, "raw_hide.yml").toPath(), "name: Raw Hide\n");

        assertTrue(integration.isIngredient("raw_hide"));
        assertTrue(logged.isEmpty());
    }

    @Test
    void aMissingItemFileIsReportedOnce() {
        assertFalse(integration.isIngredient("animal_glue"));
        assertFalse(integration.isIngredient("animal_glue"));
        assertTrue(integration.createItem("animal_glue").isEmpty());

        assertEquals(1, logged.size());
    }
}
