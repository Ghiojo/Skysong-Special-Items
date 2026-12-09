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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link ItemTemplates#save}, the API form of {@code /si saveitem [folder] [name] [-o]}. */
class ItemTemplateSaveTest extends MockBukkitTest {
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

    private static ItemStack sword(String version) {
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, "Iron Sword");
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, version);
        ItemData.from(meta).setLoreSections(List.of("physical", "functional", "skill"));
        item.setItemMeta(meta);
        return item;
    }

    @Test
    void withoutANameTheItemIsSavedUnderItsOwnName() {
        assertEquals("iron_sword", templates.save(sword(Constants.ITEM_VERSION), "", null, false));

        assertTrue(ItemTemplateRepository.savedItemFile("iron_sword").isFile());
        assertTrue(templates.ids().contains("iron_sword"));
    }

    @Test
    void aNameAndFolderGiveTheId() {
        assertEquals("weapons/excalibur", templates.save(sword(Constants.ITEM_VERSION), "weapons", "excalibur.yml", false));

        assertTrue(templates.ids().contains("weapons/excalibur"));
    }

    @Test
    void anExistingTemplateIsOnlyReplacedWhenAsked() {
        ItemStack item = sword(Constants.ITEM_VERSION);
        templates.save(item, "weapons", "excalibur", false);

        assertThrows(IllegalStateException.class, () -> templates.save(item, "weapons", "excalibur", false));
        assertEquals("weapons/excalibur", templates.save(item, "weapons", "excalibur", true));
    }

    @Test
    void anOutdatedItemIsUpgradedOnACopy() {
        ItemStack item = sword("1.1");

        templates.save(item, "", "old_sword", false);

        assertTrue(ItemTemplateRepository.savedItemFile("old_sword").isFile());
        assertEquals("1.1", item.getPersistentDataContainer().get(ItemKeys.VERSION, PersistentDataType.STRING));
    }

    @Test
    void invalidInputIsRefused() {
        ItemStack item = sword(Constants.ITEM_VERSION);

        assertThrows(IllegalArgumentException.class, () -> templates.save(item, "..", null, false));
        assertThrows(IllegalArgumentException.class, () -> templates.save(item, "", "Excalibur", false));
        assertThrows(IllegalArgumentException.class, () -> templates.save(new ItemStack(Material.STONE), "", null, false));
    }
}
