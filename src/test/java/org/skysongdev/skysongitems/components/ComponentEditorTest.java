package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests setting, resetting and removing components, and listing what an item changed. */
class ComponentEditorTest extends MockBukkitTest {
    private final List<DataComponentType> resetTypes = new ArrayList<>();
    // MockBukkit doesn't implement ItemStack.resetData, so the reset is recorded instead.
    private final ComponentEditor editor = new ComponentEditor(EditableComponents.builtIn(),
            (item, type) -> resetTypes.add(type));

    @Test
    void anItemListsTheComponentsItSet() {
        ItemStack item = new ItemStack(Material.BREAD);

        editor.set(item, "max_stack_size", List.of("16"));
        editor.set(item, "glider", List.of());

        assertEquals(Map.of("max_stack_size", "16", "glider", "on"), editor.changed(item));
    }

    @Test
    void removeTakesTheComponentOff() {
        ItemStack item = new ItemStack(Material.STICK);
        editor.set(item, "rarity", List.of("epic"));

        editor.remove(item, "rarity");

        assertFalse(item.hasData(DataComponentTypes.RARITY));
    }

    @Test
    void aNewItemHasNothingChanged() {
        assertTrue(editor.changed(new ItemStack(Material.STICK)).isEmpty());
    }

    @Test
    void resetPutsTheComponentBackToTheMaterialDefault() {
        editor.reset(new ItemStack(Material.STICK), "unbreakable");

        assertEquals(List.of(DataComponentTypes.UNBREAKABLE), resetTypes);
    }

    @Test
    void savedComponentsGoOnAnotherItemWithTheirEntries() {
        ItemStack item = new ItemStack(Material.STICK);
        editor.set(item, "max_stack_size", List.of("16"));
        editor.set(item, "unbreakable", List.of());
        editor.entries("consumable").addEntry(item, List.of("clear_all"));
        ItemStack copy = new ItemStack(Material.STICK);

        editor.apply(copy, editor.saved(item), warning -> { });

        assertEquals(editor.changed(item), editor.changed(copy));
        assertEquals(List.of("clear_all"), editor.entries("consumable").entries(copy));
    }

    @Test
    void savedEntriesReplaceTheOnesTheItemHad() {
        ItemStack copy = new ItemStack(Material.STICK);
        editor.entries("consumable").addEntry(copy, List.of("teleport", "8"));
        SavedComponents saved = new SavedComponents(Map.of("consumable", "seconds=1"),
                Map.of("consumable", List.of("clear_all")), List.of());

        editor.apply(copy, saved, warning -> { });

        assertEquals(List.of("clear_all"), editor.entries("consumable").entries(copy));
    }

    @Test
    void aSavedValueThatIsNotOneAnyMoreIsSkippedWithAWarning() {
        ItemStack copy = new ItemStack(Material.STICK);
        List<String> warnings = new ArrayList<>();
        SavedComponents saved = new SavedComponents(Map.of("max_stack_size", "500", "rarity", "rare"), Map.of(), List.of());

        editor.apply(copy, saved, warnings::add);

        assertEquals(List.of("Skipped the saved max_stack_size component: max_stack_size takes a whole number from 1 to 99"),
                warnings);
        assertEquals(Map.of("rarity", "rare"), editor.changed(copy));
    }

    @Test
    void anUnknownComponentIsRefused() {
        ItemStack item = new ItemStack(Material.STICK);

        InvalidComponentValue refusal = assertThrows(InvalidComponentValue.class,
                () -> editor.set(item, "sparkle", List.of()));

        assertEquals("There is no editable component called sparkle.", refusal.getMessage());
    }
}
