package org.skysongdev.skysongitems.commands.custommodeldata;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests how {@code /si cmd} routes its sub-commands and what tab completion offers. */
class CustomModelDataCommandTest extends CustomModelDataTestBase {
    private final CustomModelDataCommand cmdCommand = new CustomModelDataCommand();

    @Test
    void noSubcommandShowsTheCmdUsage() {
        runCmd();

        assertEquals("[SkysongItems] Usage: /si cmd <sub-command>", nextPlainMessage());
    }

    @Test
    void subcommandNameIsCaseInsensitive() {
        holdPlainItem();

        runCmd("ADD", "string", "blade");

        assertEquals(List.of("blade"), heldComponent().getStrings());
    }

    @Test
    void tabCompletionFiltersTheSubcommandsByTypedPrefix() {
        assertEquals(List.of("add", "delete", "list", "remove", "set"), tabComplete(""));
        assertEquals(List.of("remove"), tabComplete("r"));
    }

    @Test
    void tabCompletionOffersTheTypesEachSubcommandTakes() {
        assertEquals(List.of("string", "float", "flag", "color"), tabComplete("add", ""));
        assertEquals(List.of("strings", "flags", "floats", "colors"), tabComplete("set", ""));
        assertEquals(List.of("strings", "floats", "flags", "colors"), tabComplete("remove", ""));
        assertEquals(List.of("strings", "floats", "flags", "colors"), tabComplete("list", ""));
        assertEquals(List.of("floats", "flags"), tabComplete("delete", "fl"));
    }

    @Test
    void tabCompletionOffersNothingAfterTheType() {
        assertEquals(List.of(), tabComplete("set", "strings", ""));
    }

    private List<String> tabComplete(String... args) {
        return cmdCommand.onTabComplete(player, new StubCommand(), "si", args);
    }
}
