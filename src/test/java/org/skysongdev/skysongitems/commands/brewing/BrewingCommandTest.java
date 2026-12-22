package org.skysongdev.skysongitems.commands.brewing;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /si brewing meta} chooses which Skysong brew results come out clean, saved to config.yml. */
class BrewingCommandTest extends MockBukkitTest {
    private SkysongItems plugin;
    private PlayerMock player;
    private BrewingCommand command;

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
        player = server.addPlayer();
        command = new BrewingCommand(plugin::getCleanBrewResults, plugin::setCleanBrewResult,
                () -> List.of("animal_glue", "healing_potion"));
    }

    private String run(String... args) {
        command.onCommand(player, new StubCommand(), "si", args);
        String last = null;
        for (var message = player.nextComponentMessage(); message != null; message = player.nextComponentMessage()) {
            last = PlainTextComponentSerializer.plainText().serialize(message);
        }
        return last;
    }

    private List<String> savedCleanResults() {
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "config.yml"));
        return saved.getStringList("brewing.clean_results");
    }

    @Test
    void cleanSavesTheIdWithoutItsPrefixAndListsIt() {
        assertTrue(run("meta").contains("Every Skysong brew result keeps"));

        run("meta", "skysong:animal_glue", "clean");

        assertEquals(List.of("animal_glue"), savedCleanResults());
        assertTrue(plugin.getCleanBrewResults().isClean("animal_glue"));
        assertTrue(run("meta").endsWith("come out clean: animal_glue"));
        assertTrue(run("meta", "animal_glue").contains("comes out clean"));
    }

    @Test
    void keepTakesTheIdOffTheListAndSurvivesAReload() {
        run("meta", "animal_glue", "clean");

        run("meta", "animal_glue", "keep");
        plugin.reloadConfig();
        plugin.reloadScoops();

        assertFalse(plugin.getCleanBrewResults().isClean("animal_glue"));
        assertTrue(savedCleanResults().isEmpty());
        assertTrue(run("meta", "animal_glue", "keep").contains("already set to keep"));
    }

    @Test
    void anythingButKeepOrCleanShowsUsage() {
        assertTrue(run("meta", "animal_glue", "maybe").contains("Usage: /si brewing meta"));
        assertTrue(savedCleanResults().isEmpty());
    }

    @Test
    void tabCompletionOffersMetaThenIdsThenTheChoice() {
        assertEquals(List.of("meta"), tab(""));
        assertEquals(List.of("healing_potion"), tab("meta", "h"));
        assertEquals(List.of("keep", "clean"), tab("meta", "animal_glue", ""));
    }

    private List<String> tab(String... args) {
        return command.onTabComplete(player, new StubCommand(), "si", args);
    }

    private static final class StubCommand extends Command {
        private StubCommand() {
            super("si");
        }

        @Override
        public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
            return true;
        }
    }
}
