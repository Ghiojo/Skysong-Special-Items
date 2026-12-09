package org.skysongdev.skysongitems.utils;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that a saved item keeps the vanilla components of the item it was saved from. */
class SavedItemComponentsTest extends MockBukkitTest {
    private SkysongItems plugin;

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
    }

    /** A SkysongItems stick that stacks to 16 and can't break. */
    private ItemStack stickWithComponents() {
        ItemStack item = new ItemStack(Material.STICK);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, "Wand");
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        ItemData.from(meta).setLoreSections(List.of("physical"));
        item.setItemMeta(meta);
        plugin.getComponentEditor().set(item, "max_stack_size", List.of("16"));
        plugin.getComponentEditor().set(item, "unbreakable", List.of());
        return item;
    }

    @Test
    void anItemLoadedFromItsSavedFileHasItsComponents() {
        String id = ItemTemplateRepository.save(new SkysongItem(stickWithComponents()), "components_test");
        File file = ItemTemplateRepository.savedItemFile(id);

        ItemStack loaded = ItemFactory.create(ItemTemplateRepository.load(file));

        assertEquals(16, loaded.getData(DataComponentTypes.MAX_STACK_SIZE));
        assertTrue(loaded.hasData(DataComponentTypes.UNBREAKABLE));
    }

    @Test
    void aRebuildKeepsTheComponents() {
        ItemStack rebuilt = SkysongItemsApi.get().templates().rebuild(stickWithComponents());

        assertEquals(16, rebuilt.getData(DataComponentTypes.MAX_STACK_SIZE));
    }
}
