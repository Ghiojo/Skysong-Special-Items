package org.skysongdev.skysongitems.commands.custommodeldata;

import org.bukkit.Color;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@code /si cmd remove <strings|floats|flags|colors> <position> [true|false]}, which blanks the value at
 * that position, or removes the position when the last argument is true.
 */
class RemoveCustomModelDataTest extends CustomModelDataTestBase {
    @Test
    void stringIsBlankedAndTheOthersKeepTheirPositions() {
        holdItemWith(component -> component.setStrings(List.of("blade", "hilt", "pommel")));

        runCmd("remove", "strings", "2");

        assertEquals(List.of("blade", "", "pommel"), heldComponent().getStrings());
        assertEquals("[SkysongItems] Successfully removed string custom model data with index 2 from the item!", nextPlainMessage());
    }

    @Test
    void floatIsSetToZero() {
        holdItemWith(component -> component.setFloats(List.of(1f, 2f)));

        runCmd("remove", "floats", "1");

        assertEquals(List.of(0f, 2f), heldComponent().getFloats());
    }

    @Test
    void flagIsSetToFalse() {
        holdItemWith(component -> component.setFlags(List.of(true, true)));

        runCmd("remove", "flags", "2");

        assertEquals(List.of(true, false), heldComponent().getFlags());
    }

    @Test
    void colorIsSetToBlack() {
        holdItemWith(component -> component.setColors(List.of(Color.RED)));

        runCmd("remove", "colors", "1");

        assertEquals(List.of(Color.BLACK), heldComponent().getColors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"true", "T"})
    void deleteFlagRemovesThePositionSoLaterValuesMoveUp(String deleteFlag) {
        holdItemWith(component -> component.setStrings(List.of("blade", "hilt", "pommel")));

        runCmd("remove", "strings", "2", deleteFlag);

        assertEquals(List.of("blade", "pommel"), heldComponent().getStrings());
    }

    @Test
    void falseDeleteFlagOnlyBlanksTheValue() {
        holdItemWith(component -> component.setFloats(List.of(1f, 2f)));

        runCmd("remove", "floats", "1", "f");

        assertEquals(List.of(0f, 2f), heldComponent().getFloats());
    }

    @Test
    void unknownDeleteFlagIsRefused() {
        holdItemWith(component -> component.setStrings(List.of("blade")));

        runCmd("remove", "strings", "1", "maybe");

        assertEquals("[SkysongItems] Invalid value provided. If you plan on deleting the position you must put 'true' or 'false' as the value",
                nextPlainMessage());
        assertEquals(List.of("blade"), heldComponent().getStrings());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "strings | 3   | [SkysongItems] Invalid value provided. Custom model data index is out of bounds.",
            "strings | two | [SkysongItems] Invalid value provided. Please enter a numeric value.",
            "strings | 0   | [SkysongItems] Invalid value provided. Custom model data index must be 1 or higher.",
            "size    | 1   | [SkysongItems] Invalid custom model data type. Valid types are: strings, floats, flags, colors."})
    void invalidArgumentIsRefusedAndChangesNothing(String type, String position, String message) {
        holdItemWith(component -> component.setStrings(List.of("blade", "hilt")));

        runCmd("remove", type, position);

        assertEquals(message, nextPlainMessage());
        assertEquals(List.of("blade", "hilt"), heldComponent().getStrings());
    }

    @Test
    void itemWithoutCustomModelDataIsRefused() {
        holdPlainItem();

        runCmd("remove", "strings", "1");

        assertEquals("[SkysongItems] This item does not have custom model data!", nextPlainMessage());
    }

    @Test
    void missingPositionShowsTheUsage() {
        holdPlainItem();

        runCmd("remove", "strings");

        assertEquals("[SkysongItems] Usage: /addcmd <custom_model_data_id> <value> <optional: true/false/t/f>"
                + " (only needed if you want to delete the position instead of just setting it to an empty value)", nextPlainMessage());
    }
}
