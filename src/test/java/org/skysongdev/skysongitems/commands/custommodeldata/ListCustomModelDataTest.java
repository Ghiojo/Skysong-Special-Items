package org.skysongdev.skysongitems.commands.custommodeldata;

import org.bukkit.Color;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests {@code /si cmd list <strings|floats|flags|colors>}. */
class ListCustomModelDataTest extends CustomModelDataTestBase {
    @Test
    void listsEachValueWithItsPosition() {
        holdItemWith(component -> component.setStrings(List.of("blade", "hilt")));

        runCmd("list", "strings");

        assertEquals("[SkysongItems] Custom Model Data Strings: ", nextPlainMessage());
        assertEquals("[SkysongItems] 1) blade", nextPlainMessage());
        assertEquals("[SkysongItems] 2) hilt", nextPlainMessage());
        assertNull(nextPlainMessage());
    }

    @Test
    void listsFloatsFlagsAndColors() {
        holdItemWith(component -> {
            component.setFloats(List.of(1.5f));
            component.setFlags(List.of(true));
            component.setColors(List.of(Color.RED));
        });

        runCmd("list", "floats");
        runCmd("list", "flags");
        runCmd("list", "colors");

        assertEquals(List.of("[SkysongItems] Custom Model Data Floats: ", "[SkysongItems] 1) 1.5",
                "[SkysongItems] Custom Model Data Flags: ", "[SkysongItems] 1) true",
                "[SkysongItems] Custom Model Data Colors: ", "[SkysongItems] 1) " + Color.RED), drainMessages());
    }

    @Test
    void unknownTypeIsRefused() {
        holdItemWith(component -> component.setStrings(List.of("blade")));

        runCmd("list", "size");

        assertEquals("[SkysongItems] Invalid custom model data type provided! Valid types are: strings, floats, flags, colors.", nextPlainMessage());
    }

    @Test
    void missingTypeShowsTheUsage() {
        holdItemWith(component -> component.setStrings(List.of("blade")));

        runCmd("list");

        assertEquals("[SkysongItems] Usage: /si cmd list <strings|floats|flags|colors>", nextPlainMessage());
    }

    @Test
    void itemWithoutCustomModelDataIsRefused() {
        holdPlainItem();

        runCmd("list", "strings");

        assertEquals("[SkysongItems] This item does not have custom model data!", nextPlainMessage());
    }

    private List<String> drainMessages() {
        List<String> messages = new ArrayList<>();
        String message;
        while ((message = nextPlainMessage()) != null) {
            messages.add(message);
        }
        return messages;
    }
}
