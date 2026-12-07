package org.skysongdev.skysongitems.commands.custommodeldata;

import org.bukkit.Color;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Tests {@code /si cmd add <string|float|flag|color> <value>}. */
class AddCustomModelDataTest extends CustomModelDataTestBase {
    @Test
    void stringIsAppendedAfterTheExistingOnes() {
        holdItemWith(component -> component.setStrings(List.of("blade")));

        runCmd("add", "string", "hilt");

        assertEquals(List.of("blade", "hilt"), heldComponent().getStrings());
        assertEquals("[SkysongItems] Custom model data with ID hilt added successfully!", nextPlainMessage());
    }

    @Test
    void addWorksOnAnItemWithoutCustomModelData() {
        holdPlainItem();

        runCmd("add", "float", "1.5");

        assertEquals(List.of(1.5f), heldComponent().getFloats());
    }

    @Test
    void flagIsAppendedIgnoringCase() {
        holdPlainItem();

        runCmd("add", "flag", "TRUE");

        assertEquals(List.of(true), heldComponent().getFlags());
    }

    @Test
    void colorIsReadAsRedGreenBlue() {
        holdPlainItem();

        runCmd("add", "color", "255, 0,10");

        assertEquals(List.of(Color.fromRGB(255, 0, 10)), heldComponent().getColors());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "float | heavy | [SkysongItems] Invalid float value provided. Please enter a numeric value.",
            "flag  | yes   | [SkysongItems] Invalid flag value provided. Please enter true or false.",
            "color | 255,0 | [SkysongItems] Invalid color format. Please enter in R,G,B format.",
            "color | a,b,c | [SkysongItems] Invalid color value provided. Please enter numeric RGB values in R,G,B format.",
            "color | 256,0,0 | [SkysongItems] Invalid color value provided. R, G and B must each be between 0 and 255.",
            "size  | 3     | [SkysongItems] Invalid custom model data type. Valid types are: string, float, flag, color."})
    void invalidValueIsRefusedAndAddsNothing(String type, String value, String message) {
        holdPlainItem();

        runCmd("add", type, value);

        assertEquals(message, nextPlainMessage());
        assertFalse(heldItemHasComponent());
    }

    @Test
    void emptyHandIsRefused() {
        runCmd("add", "string", "hilt");

        assertEquals("[SkysongItems] You must be holding an item to use this command!", nextPlainMessage());
    }

    @Test
    void wrongNumberOfArgumentsShowsTheUsage() {
        holdPlainItem();

        runCmd("add", "string");

        assertEquals("[SkysongItems] Usage: /si cmd add <string|float|flag|color> <value>", nextPlainMessage());
    }
}
