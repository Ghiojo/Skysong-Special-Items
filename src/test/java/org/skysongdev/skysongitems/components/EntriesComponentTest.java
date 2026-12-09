package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the list parts of consumable and tool, and food adding a consumable. */
class EntriesComponentTest extends MockBukkitTest {
    private final ComponentEditor editor = new ComponentEditor(EditableComponents.builtIn());
    private final ItemStack item = new ItemStack(Material.STICK);

    private static List<String> words(String typed) {
        return Arrays.asList(typed.split(" "));
    }

    private void add(String componentId, String entry) {
        editor.entries(componentId).addEntry(item, words(entry));
    }

    @ParameterizedTest
    @ValueSource(strings = {"apply speed 30 2 chance=0.5", "remove poison wither", "clear_all", "teleport 16",
            "sound minecraft:entity.player.burp"})
    void eachConsumableEffectShowsTheWayItIsTyped(String entry) {
        add("consumable", entry);

        assertEquals(List.of(entry), editor.entries("consumable").entries(item));
    }

    @Test
    void anEffectWithoutLevelOrChanceGetsLevelOneAndAlwaysApplies() {
        add("consumable", "apply regeneration 5");

        assertEquals(List.of("apply regeneration 5 1 chance=1"), editor.entries("consumable").entries(item));
    }

    @Test
    void addingAnEffectToAnItemWithoutConsumableGivesItTheDefaults() {
        add("consumable", "clear_all");

        assertEquals("seconds=1.6 animation=eat sound=minecraft:entity.generic.eat particles=true",
                editor.component("consumable").describeOn(item).orElseThrow());
    }

    @Test
    void settingTheValueKeepsTheEntries() {
        add("consumable", "clear_all");

        editor.set(item, "consumable", List.of("seconds=0.5"));

        assertEquals(List.of("clear_all"), editor.entries("consumable").entries(item));
    }

    @Test
    void removingAnEntryByNumberKeepsTheOthersInOrder() {
        add("consumable", "clear_all");
        add("consumable", "teleport 8");
        add("consumable", "sound minecraft:entity.player.burp");

        editor.entries("consumable").removeEntry(item, 2);

        assertEquals(List.of("clear_all", "sound minecraft:entity.player.burp"), editor.entries("consumable").entries(item));
    }

    @Test
    void anEntryNumberTheItemDoesNotHaveIsRefused() {
        add("consumable", "clear_all");
        ComponentEntries entries = editor.entries("consumable");

        InvalidComponentValue refusal = assertThrows(InvalidComponentValue.class, () -> entries.removeEntry(item, 3));

        assertEquals("consumable has no entry 3.", refusal.getMessage());
    }

    @Test
    void anUnknownEffectIsNamed() {
        ComponentEntries entries = editor.entries("consumable");

        InvalidComponentValue refusal = assertThrows(InvalidComponentValue.class,
                () -> entries.addEntry(item, words("apply flying 10")));

        assertEquals("consumable: there is no effect called flying", refusal.getMessage());
    }

    @Test
    void aToolRuleListsItsBlocksSpeedAndDrops() {
        add("tool", "stone dirt speed=8 drops=true");
        add("tool", "glass");

        assertEquals(List.of("stone dirt speed=8 drops=true", "glass"), editor.entries("tool").entries(item));
    }

    @Test
    void onlyConsumableAndToolHaveEntries() {
        InvalidComponentValue refusal = assertThrows(InvalidComponentValue.class, () -> editor.entries("food"));

        assertEquals("food has no entries; only consumable and tool do.", refusal.getMessage());
    }

    @Test
    void foodOnAnItemThatIsNotConsumableAddsADefaultConsumable() {
        Optional<String> note = editor.set(item, "food", List.of("nutrition=4"));

        assertTrue(item.hasData(DataComponentTypes.CONSUMABLE));
        assertEquals("Food only works on consumable items, so a default consumable was added (1.6 seconds, eat).",
                note.orElseThrow());
    }

    @Test
    void foodOnAConsumableItemKeepsItsConsumable() {
        editor.set(item, "consumable", List.of("seconds=0.5"));

        Optional<String> note = editor.set(item, "food", List.of("nutrition=4"));

        assertTrue(note.isEmpty());
        assertEquals(0.5f, item.getData(DataComponentTypes.CONSUMABLE).consumeSeconds());
    }
}
