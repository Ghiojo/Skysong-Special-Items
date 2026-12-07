package org.skysongdev.skysongitems.commands.custommodeldata;

import org.bukkit.Color;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests {@code /si cmd set <strings|floats|flags|colors> <position> <value>}; positions count from 1. */
class SetCustomModelDataTest extends CustomModelDataTestBase {
    @Test
    void stringReplacesTheValueAtThePosition() {
        holdItemWith(component -> component.setStrings(List.of("blade", "hilt")));

        runCmd("set", "strings", "2", "guard");

        assertEquals(List.of("blade", "guard"), heldComponent().getStrings());
        assertEquals("[SkysongItems] Successfully set strings custom model data with index 2 to guard!", nextPlainMessage());
    }

    @Test
    void positionPastTheEndFillsTheGapWithEmptyStrings() {
        holdItemWith(component -> component.setStrings(List.of("blade")));

        runCmd("set", "strings", "3", "pommel");

        assertEquals(List.of("blade", "", "pommel"), heldComponent().getStrings());
    }

    @Test
    void floatPositionPastTheEndFillsTheGapWithZero() {
        holdItemWith(component -> component.setFloats(List.of(1f)));

        runCmd("set", "floats", "3", "2.5");

        assertEquals(List.of(1f, 0f, 2.5f), heldComponent().getFloats());
    }

    @Test
    void flagPositionPastTheEndFillsTheGapWithFalse() {
        holdItemWith(component -> component.setFlags(List.of(true)));

        runCmd("set", "flags", "3", "true");

        assertEquals(List.of(true, false, true), heldComponent().getFlags());
    }

    @Test
    void colorPositionPastTheEndFillsTheGapWithBlack() {
        holdItemWith(component -> component.setColors(List.of(Color.WHITE)));

        runCmd("set", "colors", "3", "0,128,255");

        assertEquals(List.of(Color.WHITE, Color.BLACK, Color.fromRGB(0, 128, 255)), heldComponent().getColors());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "strings | one   | x     | [SkysongItems] Invalid value provided. Please enter a numeric value.",
            "strings | 0     | x     | [SkysongItems] Invalid value provided. Custom model data index must be 1 or higher.",
            "floats  | 1     | heavy | [SkysongItems] Invalid value provided. Please enter a numeric value.",
            "flags   | 1     | yes   | [SkysongItems] Invalid value provided. Please enter a boolean value (true/false).",
            "colors  | 1     | 255,0 | [SkysongItems] Invalid value provided. Please enter a color in the format R,G,B (e.g. 255,0,0 for red).",
            "colors  | 1     | a,b,c | [SkysongItems] Invalid value provided. Please enter a color in the format R,G,B (e.g. 255,0,0 for red).",
            "colors  | 1     | 0,-1,0 | [SkysongItems] Invalid color value provided. R, G and B must each be between 0 and 255.",
            "size    | 1     | 3     | [SkysongItems] Invalid custom model data type. Valid types are: strings, floats, flags, colors."})
    void invalidArgumentIsRefusedAndChangesNothing(String type, String position, String value, String message) {
        holdItemWith(component -> component.setStrings(List.of("blade")));

        runCmd("set", type, position, value);

        assertEquals(message, nextPlainMessage());
        assertEquals(List.of("blade"), heldComponent().getStrings());
        assertEquals(List.of(), heldComponent().getFloats());
        assertEquals(List.of(), heldComponent().getFlags());
        assertEquals(List.of(), heldComponent().getColors());
    }

    @Test
    void itemWithoutCustomModelDataIsRefused() {
        holdPlainItem();

        runCmd("set", "strings", "1", "blade");

        assertEquals("[SkysongItems] This item does not have custom model data!", nextPlainMessage());
    }

    @Test
    void emptyHandIsRefused() {
        runCmd("set", "strings", "1", "blade");

        assertEquals("[SkysongItems] You must be holding an item to use this command!", nextPlainMessage());
    }

    @Test
    void wrongNumberOfArgumentsShowsTheUsage() {
        holdPlainItem();

        runCmd("set", "strings", "1");

        assertEquals("[SkysongItems] Usage: /si cmd set <strings|floats|flags|colors> <position> <value>", nextPlainMessage());
    }
}
