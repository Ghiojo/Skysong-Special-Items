package org.skysongdev.skysongitems.apiimpl;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.api.ItemTemplates;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link ItemTemplates#idsWithMaterialId}, the lookup TheBrewingProject recipes use. */
class ItemTemplatesByMaterialIdTest extends MockBukkitTest {
    private ItemTemplates templates;

    @BeforeEach
    void setUp() throws IOException {
        loadTestPlugin();
        templates = SkysongItemsApi.get().templates();
        try (Stream<Path> paths = Files.walk(ItemTemplateRepository.generatedItemsFolder().toPath())) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    private static ItemStack glue(String materialId) {
        ItemStack item = new ItemStack(Material.SLIME_BALL);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, "Animal Glue");
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        meta.getPersistentDataContainer().set(ItemKeys.MATERIAL_ID, PersistentDataType.STRING, materialId);
        ItemData.from(meta).setLoreSections(List.of("physical", "functional", "skill"));
        item.setItemMeta(meta);
        return item;
    }

    @Test
    void givesEverySavedItemWithTheMaterialIdInOrder() {
        templates.save(glue("animal_glue"), "material", "animal_glue", false);
        templates.save(glue("animal_glue"), "", "glue_copy", false);
        templates.save(glue("fish_glue"), "material", "fish_glue", false);

        assertEquals(List.of("glue_copy", "material/animal_glue"), templates.idsWithMaterialId("animal_glue"));
    }

    @Test
    void isEmptyForAnUnknownMaterialId() {
        templates.save(glue("animal_glue"), "material", "animal_glue", false);

        assertTrue(templates.idsWithMaterialId("raw_hide").isEmpty());
        assertTrue(templates.idsWithMaterialId(null).isEmpty());
    }
}
