package org.skysongdev.skysongitems.utils;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.timer.ItemTimer;
import org.skysongdev.skysongitems.timer.ItemTimerStore;
import org.skysongdev.skysongitems.timer.TimerTemplate;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Characterisation tests for saving and loading item templates. Tag/value pairing is
 * covered separately by {@link ItemFileTagValuesTest}.
 */
class ItemTemplateRepositoryTest extends MockBukkitTest {
    private static final String NAME = "Template Item";
    private static final String FILE_NAME = "template_item.yml";

    @BeforeEach
    void loadPlugin() {
        loadTestPlugin();
    }

    private static SkysongItem item(String type, NamespacedKey itemModel) {
        return new SkysongItem(NAME, new ArrayList<>(List.of("physical", "functional", "skill")),
                type, itemModel, "1,3", "charges", Map.of());
    }

    private static File savedFile() {
        return new File(ItemTemplateRepository.generatedItemsFolder(), FILE_NAME);
    }

    private static SkysongItem saveAndLoad(SkysongItem item) {
        ItemTemplateRepository.save(item);
        return ItemTemplateRepository.load(savedFile());
    }

    private static void deleteRecursively(File folder) throws IOException {
        if (!folder.exists()) {
            return;
        }
        try (var paths = Files.walk(folder.toPath())) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    @Test
    void generatedItemsFolderIsCreatedWhenMissing() throws IOException {
        File folder = new File(SkysongItems.getPlugin().getDataFolder(), "GeneratedItems");
        deleteRecursively(folder);
        assertFalse(folder.exists());

        File returned = ItemTemplateRepository.generatedItemsFolder();

        assertEquals(folder, returned);
        assertTrue(returned.isDirectory());
    }

    @Test
    void saveNamesTheFileAfterTheFormattedItemName() {
        ItemTemplateRepository.save(item("STONE", null));

        assertTrue(savedFile().isFile());
    }

    @Test
    void plainFieldsSurviveSaveAndLoad() {
        SkysongItem loaded = saveAndLoad(item("STONE", null));

        assertEquals(NAME, loaded.getName());
        assertEquals(List.of("physical", "functional", "skill"), loaded.getLore());
        assertEquals("STONE", loaded.getType());
        assertEquals("1,3", loaded.getDeleted());
        assertEquals("charges", loaded.getTraits());
    }

    @Test
    void itemModelSurvivesSaveAndLoad() {
        NamespacedKey model = new NamespacedKey("skysong", "wand");

        assertEquals(model, saveAndLoad(item("STONE", model)).getItemModel());
    }

    @Test
    void templateWithoutItemModelLoadsWithNone() {
        assertNull(saveAndLoad(item("STONE", null)).getItemModel());
    }

    @Test
    void itemModelWithoutAKeyLoadsAsNone() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", NAME);
        yaml.set("type", "STONE");
        yaml.set("itemModel", "skysong:");
        yaml.save(savedFile());

        assertNull(ItemTemplateRepository.load(savedFile()).getItemModel());
    }

    @Test
    void missingDeletedLinesAndTraitsLoadAsEmpty() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", NAME);
        yaml.set("type", "STONE");
        yaml.save(savedFile());

        SkysongItem loaded = ItemTemplateRepository.load(savedFile());

        assertEquals("", loaded.getDeleted());
        assertEquals("", loaded.getTraits());
    }

    @Test
    void traitsAreSavedUnderTheTraitsField() {
        ItemTemplateRepository.save(item("STONE", null));

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(savedFile());
        assertEquals("charges", yaml.getString("traits"));
        assertFalse(yaml.contains("properties"));
    }

    @Test
    void templatesSavedBeforeTheRenameLoadTheirTraits() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", NAME);
        yaml.set("type", "STONE");
        yaml.set("properties", "charges;spell");
        yaml.save(savedFile());

        assertEquals("charges;spell", ItemTemplateRepository.load(savedFile()).getTraits());
    }

    @Test
    void customModelDataSurvivesSaveAndLoad() {
        CustomModelData data = new CustomModelData(List.of(1.5f, 2f), List.of(true, false),
                List.of("glow"), List.of(Color.fromRGB(10, 20, 30)));

        CustomModelData loaded = saveAndLoad(item("STONE", null).withCustomModelData(data)).getCustomModelData();

        assertEquals(List.of(1.5f, 2f), loaded.getFloats());
        assertEquals(List.of(true, false), loaded.getFlags());
        assertEquals(List.of("glow"), loaded.getStrings());
        assertEquals(List.of(Color.fromRGB(10, 20, 30)), loaded.getColors());
    }

    @Test
    void savedItemWithoutCustomModelDataLoadsAndBuildsWithoutIt() {
        SkysongItem loaded = saveAndLoad(item("STONE", null));

        assertNull(loaded.getCustomModelData());
        assertFalse(ItemFactory.create(loaded).hasData(DataComponentTypes.CUSTOM_MODEL_DATA));
    }

    @Test
    void customModelDataSavedAsEmptyListsLoadsAsNone() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", NAME);
        yaml.set("type", "STONE");
        yaml.set("customModelData.floats", List.of());
        yaml.set("customModelData.flags", List.of());
        yaml.set("customModelData.strings", List.of());
        yaml.set("customModelData.colors", List.of());
        yaml.save(savedFile());

        assertNull(ItemTemplateRepository.load(savedFile()).getCustomModelData());
    }

    @Test
    void emptyCustomModelDataIsNotSaved() {
        CustomModelData empty = new CustomModelData(List.of(), List.of(), List.of(), List.of());

        ItemTemplateRepository.save(item("STONE", null).withCustomModelData(empty));

        assertFalse(YamlConfiguration.loadConfiguration(savedFile()).contains("customModelData"));
    }

    @Test
    void malformedCustomModelDataColoursAreSkipped() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", NAME);
        yaml.set("type", "STONE");
        yaml.set("customModelData.colors", List.of("1,2", "a,b,c", " 4, 5, 6 "));
        yaml.save(savedFile());

        CustomModelData loaded = ItemTemplateRepository.load(savedFile()).getCustomModelData();

        assertEquals(List.of(Color.fromRGB(4, 5, 6)), loaded.getColors());
    }

    @Test
    void skullOwnerSurvivesSaveAndLoad() {
        SkysongItem skull = new SkysongSkullItem(item("PLAYER_HEAD", null),
                "00000000-0000-0000-0000-000000000001", "Steve", "texture-value");

        SkysongSkullItem loaded = assertInstanceOf(SkysongSkullItem.class, saveAndLoad(skull));

        assertEquals("00000000-0000-0000-0000-000000000001", loaded.getId());
        assertEquals("Steve", loaded.getPlayerName());
        assertEquals("texture-value", loaded.getTexture());
    }

    @Test
    void potionColourSurvivesSaveAndLoad() {
        SkysongItem potion = new SkysongPotionItem(item("SPLASH_POTION", null), Color.AQUA);

        SkysongPotionItem loaded = assertInstanceOf(SkysongPotionItem.class, saveAndLoad(potion));

        assertEquals(Color.AQUA, loaded.getColor());
    }

    @Test
    void saveIntoAFolderWritesInsideThatSubfolder() {
        String id = ItemTemplateRepository.save(item("STONE", null), "weapons/swords");

        assertEquals("weapons/swords/template_item", id);
        File expected = new File(ItemTemplateRepository.generatedItemsFolder(), "weapons/swords/" + FILE_NAME);
        assertTrue(expected.isFile());
        assertEquals(expected, ItemTemplateRepository.savedItemFile(id));
    }

    @Test
    void saveWithoutAFolderKeepsTheTopLevelId() {
        assertEquals("template_item", ItemTemplateRepository.save(item("STONE", null), ""));
        assertTrue(savedFile().isFile());
    }

    @Test
    void itemSavedInAFolderLoadsBackFromItsId() {
        String id = ItemTemplateRepository.save(item("STONE", null), "weapons");

        assertEquals(NAME, ItemTemplateRepository.load(ItemTemplateRepository.savedItemFile(id)).getName());
    }

    @Test
    void savedItemIdsIncludeSubfoldersAndSkipOtherFiles() throws IOException {
        deleteRecursively(ItemTemplateRepository.generatedItemsFolder());
        ItemTemplateRepository.save(item("STONE", null));
        ItemTemplateRepository.save(item("STONE", null), "weapons/swords");
        Files.writeString(new File(ItemTemplateRepository.generatedItemsFolder(), "notes.txt").toPath(), "not an item");

        assertEquals(List.of("template_item", "weapons/swords/template_item"), ItemTemplateRepository.savedItemIds());
    }

    @Test
    void savedItemFoldersListEveryNestedFolder() throws IOException {
        deleteRecursively(ItemTemplateRepository.generatedItemsFolder());
        ItemTemplateRepository.save(item("STONE", null), "weapons/swords");
        ItemTemplateRepository.save(item("STONE", null), "armor");

        assertEquals(List.of("armor", "weapons", "weapons/swords"), ItemTemplateRepository.savedItemFolders());
    }

    @ParameterizedTest
    @ValueSource(strings = {"weapons", "weapons/swords", "tier_1", "two-handed", "a/b/c"})
    void folderNamesMadeOfAllowedCharactersAreValid(String folder) {
        assertTrue(ItemTemplateRepository.isValidFolder(folder));
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", "../outside", "weapons/../..", "/etc", "weapons/", "weapons//swords",
            "weapons\\swords", "C:/items", "Weapons", "my weapons", "."})
    void foldersThatCouldLeaveGeneratedItemsAreInvalid(String folder) {
        assertFalse(ItemTemplateRepository.isValidFolder(folder));
    }

    @Test
    void saveRefusesAnInvalidFolderAndWritesNothing() {
        File outside = new File(SkysongItems.getPlugin().getDataFolder(), FILE_NAME);
        SkysongItem item = item("STONE", null);

        assertThrows(IllegalArgumentException.class, () -> ItemTemplateRepository.save(item, ".."));
        assertFalse(outside.exists());
    }

    @Test
    void savedItemsKeepTheirTimersAsSpansAndEveryItemMadeFromThemStartsItsOwnClock() {
        ItemStack held = ItemFactory.create(item("IRON_SWORD", null));
        ItemTimerStore.write(held, List.of(
                new ItemTimer("real", 5, "remove_trait", "honed", null, "24h", null),
                new ItemTimer("real", 7, "add_tag", "arcrot", "-1", "1d", "1d")));
        long before = System.currentTimeMillis();

        SkysongItem loaded = saveAndLoad(new SkysongItem(held));
        List<ItemTimer> started = ItemTimerStore.read(ItemFactory.create(loaded).getPersistentDataContainer());

        assertEquals(List.of(new TimerTemplate("real", "remove_trait", "honed", null, "24h", false),
                new TimerTemplate("real", "add_tag", "arcrot", "-1", "1d", true)), loaded.getTimers());
        assertTrue(started.get(0).due() >= before + 86_400_000L);
        assertEquals("1d", started.get(1).every());
        String yaml = YamlConfiguration.loadConfiguration(savedFile()).saveToString();
        assertTrue(yaml.contains("after: 24h") && yaml.contains("every: 1d") && !yaml.contains("clock"), yaml);
    }
}
