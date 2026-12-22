package org.skysongdev.skysongitems.integration;

import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.brewing.BrewingTemplates;
import org.skysongdev.skysongitems.testsupport.RecordedLogs;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;
import org.skysongdev.skysongitems.utils.SkysongItem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the order {@code skysong:<id>} is looked up in: {@code brewing/<id>.yml}, the saved
 * item {@code <id>}, then the one saved item with that material_id.
 */
class BrewingTemplateLookupTest extends MockBukkitTest {
    private final TBPSkysongIntegration integration = new TBPSkysongIntegration();
    private final RecordedLogs logs = new RecordedLogs();
    private SkysongItems plugin;

    @BeforeEach
    void loadPlugin() throws IOException {
        plugin = loadTestPlugin();
        try (Stream<Path> paths = Files.walk(ItemTemplateRepository.generatedItemsFolder().toPath())) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
        plugin.getLogger().addHandler(logs);
    }

    @AfterEach
    void stopRecording() {
        plugin.getLogger().removeHandler(logs);
    }

    private void save(String folder, String name, String itemName, String materialId) {
        ItemTemplateRepository.save(new SkysongItem(BrewingTemplates.skysongItem(itemName, materialId)), folder, name);
        plugin.fixFilePaths();
    }

    private String createdName(String id) {
        ItemStack item = integration.createItem(id).orElseThrow();
        return item.getPersistentDataContainer().get(ItemKeys.NAME, PersistentDataType.STRING);
    }

    @Test
    void aBrewingFileComesFirst() throws IOException {
        save("", "animal_glue", "Saved Glue", "animal_glue");
        BrewingTemplates.writeBrewing(plugin, "animal_glue", BrewingTemplates.skysongItem("Brewing Glue", "animal_glue"));

        assertEquals("Brewing Glue", createdName("animal_glue"));
    }

    @Test
    void aSavedItemIdInAFolderIsFound() {
        save("material", "animal_glue", "Saved Glue", "glue");

        assertEquals("Saved Glue", createdName("material/animal_glue"));
    }

    @Test
    void theOneSavedItemWithTheMaterialIdIsFound() {
        save("material", "animal_glue", "Saved Glue", "animal_glue");

        assertEquals("Saved Glue", createdName("animal_glue"));
        assertTrue(integration.isIngredient("animal_glue"));
    }

    @Test
    void aSharedMaterialIdFindsNothingAndNamesBothItems() {
        save("material", "animal_glue", "Saved Glue", "animal_glue");
        save("", "glue_copy", "Glue Copy", "animal_glue");

        assertTrue(integration.createItem("animal_glue").isEmpty());
        assertTrue(integration.createItem("animal_glue").isEmpty());

        assertEquals(1, logs.records().stream().filter(log -> log.getMessage().contains("material/animal_glue, glue_copy")
                || log.getMessage().contains("glue_copy, material/animal_glue")).count());
    }
}
