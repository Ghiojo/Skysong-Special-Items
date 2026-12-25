package org.skysongdev.skysongitems.apiimpl;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.ItemTags;
import org.skysongdev.skysongitems.api.ItemTimer;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Array tags through {@code tags()}: the distinct string array effects and the float array doses. */
class ArrayTagApiTest extends MockBukkitTest {
    private ItemTags tags;

    @BeforeEach
    void enablePlugin() {
        SkysongItems plugin = loadTestPlugin();
        FileConfiguration config = plugin.getConfig();
        config.set("tags.effects.namespace", "effects");
        config.set("tags.effects.type", "string_array");
        config.set("tags.effects.distinct", true);
        config.set("tags.doses.namespace", "doses");
        config.set("tags.doses.type", "float_array");
        plugin.getTagRegistry().load(config, plugin.getLogger());
        tags = SkysongItemsApi.get().tags();
    }

    private static ItemStack skysongItem() {
        ItemStack item = new ItemStack(Material.BREAD);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        item.setItemMeta(meta);
        return item;
    }

    @Test
    void aListIsSetAndReadBackAsTheArraysType() {
        ItemStack item = skysongItem();

        tags.set(item, "effects", List.of("Fire resistance", "#1", "a, b"));
        tags.set(item, "doses", List.of(1, 2.5));

        assertEquals(Optional.of(List.of("Fire resistance", "#1", "a, b")), tags.getStringArray(item, "effects"));
        assertEquals(Optional.of(List.of(1f, 2.5f)), tags.getFloatArray(item, "doses"));
        assertEquals(Optional.empty(), tags.getIntArray(item, "doses"), "a float array is not an int array");
        assertThrows(IllegalArgumentException.class, () -> tags.set(item, "effects", List.of(1)));
        assertThrows(IllegalArgumentException.class, () -> tags.set(item, "effects", "Haste"));
    }

    @Test
    void valuesAreAddedAndTakenOffByValueOrIndex() {
        ItemStack item = skysongItem();

        assertTrue(tags.addElement(item, "effects", "Haste"));
        assertTrue(tags.addElement(item, "effects", "#1"));
        assertTrue(tags.addElement(item, "effects", "Speed"));
        assertFalse(tags.addElement(item, "effects", "Haste"), "effects is distinct");
        assertTrue(tags.removeElement(item, "effects", "#1"), "the text #1, not the first value");
        assertFalse(tags.removeElement(item, "effects", "Jump"));
        assertTrue(tags.removeElementAt(item, "effects", 0));
        assertFalse(tags.removeElementAt(item, "effects", 5));

        assertEquals(Optional.of(List.of("Speed")), tags.getStringArray(item, "effects"));
        assertTrue(tags.isDistinct("Effects"));
        assertFalse(tags.isDistinct("doses"));
        assertThrows(IllegalArgumentException.class, () -> tags.addElement(item, "arcrot", 1), "arcrot is no array");
    }

    @Test
    void timedEditsAreUndoneLater() {
        ItemStack item = skysongItem();
        tags.set(item, "doses", List.of(1, 2));

        assertTrue(tags.addElementFor(item, "doses", 3, "1h"));
        assertTrue(tags.removeElementFor(item, "doses", 1, "2h"));
        assertFalse(tags.removeElementFor(item, "doses", 7, "2h"), "nothing taken off, nothing to put back");

        assertEquals(Optional.of(List.of(2f, 3f)), tags.getFloatArray(item, "doses"));
        List<ItemTimer> timers = SkysongItemsApi.get().timers().list(item);
        assertEquals(List.of("remove_element", "add_element"), timers.stream().map(ItemTimer::action).toList());
        assertEquals(List.of("3.0", "1.0"), timers.stream().map(ItemTimer::value).toList());
    }
}
