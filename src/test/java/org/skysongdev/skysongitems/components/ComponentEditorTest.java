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
    void anUnknownComponentIsRefused() {
        ItemStack item = new ItemStack(Material.STICK);

        InvalidComponentValue refusal = assertThrows(InvalidComponentValue.class,
                () -> editor.set(item, "sparkle", List.of()));

        assertEquals("There is no editable component called sparkle.", refusal.getMessage());
    }
}
