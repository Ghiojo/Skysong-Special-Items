package org.skysongdev.skysongitems.utils;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.TagType;
import org.skysongdev.skysongitems.api.event.ItemTagChangeEvent;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.testsupport.RecordedItemEvents;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Array tags: the effects string array (distinct), the doses int array and the arcrot int
 * tag from the bundled config.yml.
 */
class ArrayTagsTest extends MockBukkitTest {
    private static final NamespacedKey EFFECTS = ItemKeys.named("effects");
    private static final NamespacedKey DOSES = ItemKeys.named("doses");

    private SkysongItems plugin;
    private ItemEditor editor;

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
        editor = plugin.getItemEditor();
        FileConfiguration config = plugin.getConfig();
        config.set("tags.effects.namespace", "effects");
        config.set("tags.effects.type", "string_array");
        config.set("tags.effects.distinct", true);
        config.set("tags.doses.namespace", "doses");
        config.set("tags.doses.type", "int_array");
        plugin.getTagRegistry().load(config, plugin.getLogger());
    }

    private static ItemStack skysongItem() {
        ItemStack item = new ItemStack(Material.BREAD);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        ItemData.from(meta).setLoreSections(List.of("physical", "functional", "skill"));
        item.setItemMeta(meta);
        return item;
    }

    private static List<String> effects(ItemStack item) {
        return item.getPersistentDataContainer().get(EFFECTS, PersistentDataType.LIST.strings());
    }

    @Test
    void configuredArraysHaveTheirTypeAndOnlyDistinctOnesAreDistinct() {
        TagRegistry tags = plugin.getTagRegistry();

        assertEquals(TagType.STRING_ARRAY, TagTypes.of(tags.getType(EFFECTS)));
        assertEquals(TagType.INT_ARRAY, TagTypes.of(tags.getType(DOSES)));
        assertEquals(List.of(true, false), List.of(tags.isDistinct(EFFECTS), tags.isDistinct(DOSES)));
    }

    @Test
    void setStoresEachValueInOrderReadingQuotesAndADistinctArrayDropsRepeats() {
        ItemStack item = skysongItem();

        assertEquals(ItemEditor.Result.DONE, editor.setTag(item, "effects", "regeneration,\"fire resistance\",regeneration,\"a, b\""));

        assertEquals(List.of("regeneration", "fire resistance", "a, b"), effects(item));
    }

    @Test
    void anIntArrayRefusesAValueThatIsNotANumberAndWritesNothing() {
        ItemStack item = skysongItem();

        assertEquals(ItemEditor.Result.NOT_A_NUMBER, editor.setTag(item, "doses", "3,x,5"));

        assertNull(item.getPersistentDataContainer().get(DOSES, PersistentDataType.LIST.integers()));
    }

    @Test
    void anArrayHoldsUpTo64ValuesAndBracketsAreAnEmptyOne() {
        ItemStack item = skysongItem();

        assertEquals(ItemEditor.Result.TOO_MANY_VALUES, editor.setTag(item, "doses", String.join(",", Collections.nCopies(65, "1"))));
        assertEquals(ItemEditor.Result.DONE, editor.setTag(item, "doses", String.join(",", Collections.nCopies(64, "1"))));
        assertEquals(ItemEditor.Result.DONE, editor.setTag(item, "doses", "[]"));

        assertEquals(List.of(), item.getPersistentDataContainer().get(DOSES, PersistentDataType.LIST.integers()));
    }

    @Test
    void settingAnArrayFiresOneEventWithTheArrayTypeAndListValues() {
        RecordedItemEvents events = RecordedItemEvents.listenOn(server);
        ItemStack item = skysongItem();
        editor.setTag(item, "doses", "1,2");

        editor.setTag(item, "doses", "1,3");

        ItemTagChangeEvent event = events.tagChanges().getLast();
        assertEquals(TagType.INT_ARRAY, event.getType());
        assertEquals(List.of(List.of(1, 2), List.of(1, 3)), List.of(event.getOldValue(), event.getNewValue()));
    }

    @Test
    void addingATraitGivesItsArrayValueTagAnEmptyArray() {
        FileConfiguration config = plugin.getConfig();
        config.set("traits.hearty.type", "base");
        config.set("traits.hearty.traittype", "Food");
        config.set("traits.hearty.item", "BREAD");
        config.set("traits.hearty.valuetags", List.of("effects"));
        plugin.getTraitRegistry().load(config, plugin.getLogger());
        ItemStack item = skysongItem();

        editor.addTrait(item, "hearty");

        assertEquals(List.of(), effects(item));
    }

    @Test
    void aSavedItemStoresItsArrayAsAYamlListAndLoadsItBack() {
        ItemStack stack = skysongItem();
        editor.setTag(stack, "effects", "regeneration,\"fire resistance\"");
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, "Stew");
        stack.setItemMeta(meta);

        ItemTemplateRepository.save(new SkysongItem(stack));

        File file = new File(ItemTemplateRepository.generatedItemsFolder(), "stew.yml");
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        int index = saved.getStringList("tags").indexOf("effects");
        assertEquals(List.of("regeneration", "fire resistance"), saved.getList("values").get(index));
        assertEquals("regeneration,\"fire resistance\"", ItemTemplateRepository.load(file).getTagValues().get(EFFECTS));
    }

    @Test
    void aListGivenToATagThatIsNotAnArrayIsIgnoredWithoutShiftingTheOthers() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", "Odd");
        yaml.set("type", "STONE");
        yaml.set("tags", List.of("arcrot", "doses"));
        yaml.set("values", new ArrayList<>(List.of(List.of("1", "2"), List.of(4, 5))));
        File file = new File(ItemTemplateRepository.generatedItemsFolder(), "odd.yml");
        yaml.save(file);

        assertEquals(Map.of(DOSES, "4,5"), ItemTemplateRepository.load(file).getTagValues());
    }

    @Test
    void aRepeatingTimersCatchUpAddsAndRemovesTheValueOncePerMissedStep() {
        ItemStack item = skysongItem();

        editor.addElement(item, "doses", "2", 3);
        editor.removeElement(item, "doses", "2", 2);

        assertEquals(List.of(2), item.getPersistentDataContainer().get(DOSES, PersistentDataType.LIST.integers()));
    }

    @Test
    void anArrayValueIsComparedAsTheArrayStoresIt() {
        FileConfiguration config = plugin.getConfig();
        config.set("tags.weights.namespace", "weights");
        config.set("tags.weights.type", "float_array");
        plugin.getTagRegistry().load(config, plugin.getLogger());
        ItemStack item = skysongItem();
        editor.setTag(item, "weights", "1.5,2");

        assertEquals(ItemEditor.Result.DONE, editor.removeElement(item, "weights", "1.50"));
        assertEquals(ItemEditor.Result.NOT_A_NUMBER, editor.addElement(item, "weights", "heavy"));
        assertEquals(ItemEditor.Result.NOT_AN_ARRAY, editor.addElement(item, "arcrot", "1"));
    }
}
