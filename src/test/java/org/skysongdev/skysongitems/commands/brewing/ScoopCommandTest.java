package org.skysongdev.skysongitems.commands.brewing;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.io.File;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /si scoop} sets scoops and saves them to config.yml. */
class ScoopCommandTest extends MockBukkitTest {
    private SkysongItems plugin;
    private PlayerMock player;
    private ScoopCommand command;

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
        player = server.addPlayer();
        command = new ScoopCommand(plugin::getScoops, plugin::putScoop, plugin::removeScoop,
                () -> List.of("animal_glue", "herbal_tonic"));
    }

    private void run(String... args) {
        command.onCommand(player, new StubCommand(), "si", args);
    }

    private String lastMessage() {
        String last = null;
        for (var message = player.nextComponentMessage(); message != null; message = player.nextComponentMessage()) {
            last = PlainTextComponentSerializer.plainText().serialize(message);
        }
        return last;
    }

    private BrewScoop scoop(String name) {
        return plugin.getScoops().get(name).orElseThrow();
    }

    @Test
    void addRecipePermissionAndWearBuildAScoopSavedToConfig() {
        run("add", "ladle", "minecraft:bowl");
        run("recipe", "ladle", "add", "animal_glue");
        run("permission", "ladle", "skysong.scoop.ladle");
        run("wear", "ladle", "charges", "2", "consume");

        BrewScoop expected = new BrewScoop("ladle", "minecraft:bowl", Set.of("animal_glue"), "skysong.scoop.ladle",
                new BrewScoop.Wear(BrewScoop.Meter.CHARGES, 2, true));
        assertEquals(expected, scoop("ladle"));
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "config.yml"));
        assertEquals(List.of("animal_glue"), saved.getStringList("brewing.scoops.ladle.recipes"));
        assertEquals(2, saved.getInt("brewing.scoops.ladle.wear.cost"));
    }

    @Test
    void heldNamesTheItemInTheMainHand() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.BOWL));

        run("add", "bowl", "held");
        run("add", "hand", "hand");

        assertEquals("minecraft:bowl", scoop("bowl").item());
        assertEquals(BrewScoop.HAND, scoop("hand").item());
    }

    @Test
    void clearingPermissionAndWearAndRemovingTheScoop() {
        plugin.putScoop(new BrewScoop("ladle", "minecraft:bowl", Set.of("stew"), "a.perm",
                new BrewScoop.Wear(BrewScoop.Meter.HP, 1, false)));

        run("permission", "ladle", "none");
        run("wear", "ladle", "none");
        run("recipe", "ladle", "remove", "stew");

        assertEquals(new BrewScoop("ladle", "minecraft:bowl", Set.of(), null, null), scoop("ladle"));
        run("remove", "ladle");
        assertTrue(plugin.getScoops().all().isEmpty());
        assertEquals("[SkysongItems] Scoop ladle removed.", lastMessage());
    }

    @Test
    void badInputIsRefusedWithoutChangingAnything() {
        run("add", "ladle", "minecraft:nothing");
        assertEquals("[SkysongItems] Give the scoop's item: hand, held, minecraft:<material> or skysong:<material_id>.",
                lastMessage());
        run("recipe", "spoon", "add", "stew");
        assertEquals("[SkysongItems] There is no scoop called spoon. Add it with /si scoop add spoon.", lastMessage());

        assertTrue(plugin.getScoops().all().isEmpty());
    }

    @Test
    void tabCompletionOffersScoopsAndRecipes() {
        plugin.putScoop(new BrewScoop("ladle", "minecraft:bowl", Set.of(), null, null));

        assertEquals(List.of("ladle"), command.onTabComplete(player, new StubCommand(), "si", new String[]{"recipe", "l"}));
        assertEquals(List.of("animal_glue"),
                command.onTabComplete(player, new StubCommand(), "si", new String[]{"recipe", "ladle", "add", "an"}));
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
