package org.skysongdev.skysongitems.commands.custommodeldata;

import org.bukkit.Color;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Tests {@code /si cmd delete <strings|floats|flags|colors|all>}, which clears a whole list. */
class DeleteCustomModelDataTest extends CustomModelDataTestBase {
    /** Type argument, the list it clears, and the word the confirmation uses. */
    static Stream<Arguments> lists() {
        return Stream.of(
                Arguments.of("strings", (Function<CustomModelDataComponent, List<?>>) CustomModelDataComponent::getStrings, "string"),
                Arguments.of("floats", (Function<CustomModelDataComponent, List<?>>) CustomModelDataComponent::getFloats, "float"),
                Arguments.of("flags", (Function<CustomModelDataComponent, List<?>>) CustomModelDataComponent::getFlags, "flag"),
                Arguments.of("colors", (Function<CustomModelDataComponent, List<?>>) CustomModelDataComponent::getColors, "color"));
    }

    @ParameterizedTest
    @MethodSource("lists")
    void clearsOnlyThatList(String type, Function<CustomModelDataComponent, List<?>> list, String word) {
        holdItemWith(DeleteCustomModelDataTest::fillEveryList);

        runCmd("delete", type);

        CustomModelDataComponent component = heldComponent();
        assertEquals(List.of(), list.apply(component));
        assertEquals(3, Stream.of(component.getStrings(), component.getFloats(), component.getFlags(), component.getColors())
                .filter(values -> !values.isEmpty()).count(), "the other lists stay");
        assertEquals("[SkysongItems] Successfully deleted all " + word + " custom model data from the item!", nextPlainMessage());
    }

    @Test
    void allRemovesTheCustomModelData() {
        holdItemWith(DeleteCustomModelDataTest::fillEveryList);

        runCmd("delete", "all");

        assertFalse(heldItemHasComponent());
        assertEquals("[SkysongItems] Successfully deleted all custom model data from the item!", nextPlainMessage());
    }

    @Test
    void unknownTypeIsRefused() {
        holdItemWith(DeleteCustomModelDataTest::fillEveryList);

        runCmd("delete", "size");

        assertEquals("[SkysongItems] Invalid custom model data type! Valid types are: floats, strings, flags, colors, all", nextPlainMessage());
        assertEquals(List.of("blade"), heldComponent().getStrings());
    }

    @Test
    void missingTypeShowsTheUsageInsteadOfFailing() {
        holdItemWith(DeleteCustomModelDataTest::fillEveryList);

        assertDoesNotThrow(() -> runCmd("delete"));

        assertEquals("[SkysongItems] Usage: /si cmd delete <strings|floats|flags|colors|all>", nextPlainMessage());
        assertEquals(List.of("blade"), heldComponent().getStrings());
    }

    @Test
    void itemWithoutCustomModelDataIsRefused() {
        holdPlainItem();

        runCmd("delete", "all");

        assertEquals("[SkysongItems] This item does not have custom model data!", nextPlainMessage());
    }

    private static void fillEveryList(CustomModelDataComponent component) {
        component.setStrings(List.of("blade"));
        component.setFloats(List.of(1f));
        component.setFlags(List.of(true));
        component.setColors(List.of(Color.RED));
    }
}
