package org.skysongdev.skysongitems.commands.misc;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@code /si loaditem}. */
class LoadItemTest extends MockBukkitTest {
    private final LoadItem loadItem = new LoadItem();
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        // The messages are built with the plugin's MiniMessage instance.
        loadTestPlugin();
        player = server.addPlayer();
        player.addAttachment(SkysongItems.getPlugin(), "skysongitems.load", true);
    }

    @Test
    void withoutANameShowsTheUsage() {
        boolean handled = loadItem.onCommand(player, new StubCommand(), "si", new String[0]);

        assertTrue(handled);
        assertEquals("[SkysongItems] Usage: /loaditem <item_name>", nextPlainMessage());
        assertTrue(player.getInventory().isEmpty(), "no item is given without a name");
    }

    @Test
    void anUnknownNameIsReported() {
        loadItem.onCommand(player, new StubCommand(), "si", new String[]{"no_such_item"});

        assertEquals("[SkysongItems] Item not found!", nextPlainMessage());
    }

    @Test
    void aLoadedItemShowsItsTraitLists() throws IOException {
        SkysongItems plugin = SkysongItems.getPlugin();
        FileConfiguration config = plugin.getConfig();
        config.set("traits.agile.type", "base");
        config.set("traits.agile.traittype", "Weapon");
        config.set("traits.agile.item", "STONE");
        config.set("traits.agile.name", "Agile");
        config.set("traits.weapon_list.type", "traitlist");
        config.set("traits.weapon_list.traittype", "Display");
        config.set("traits.weapon_list.item", "PAPER");
        config.set("traits.weapon_list.name", "Weapon traits");
        config.set("traits.weapon_list.categories", List.of("Weapon"));
        plugin.getTraitRegistry().load(config, plugin.getLogger());
        YamlConfiguration saved = new YamlConfiguration();
        saved.set("name", "Pavise");
        saved.set("lore", List.of("<gray>Sturdy.", "<#424242>[Not Set]", "<#81a871>[Not Set]"));
        saved.set("type", "SHIELD");
        saved.set("deleted", "011");
        saved.set("traits", "agile;weapon_list");
        saved.save(new File(ItemTemplateRepository.generatedItemsFolder(), "listed_pavise.yml"));
        plugin.fixFilePaths();

        loadItem.onCommand(player, new StubCommand(), "si", new String[]{"listed_pavise"});

        ItemStack loaded = player.getInventory().getItem(0);
        List<String> lore = loaded.lore().stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
        assertEquals(List.of("Sturdy.", "", "Agile"), lore, "the trait list prints the weapon trait");
    }

    private String nextPlainMessage() {
        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }

    /** The command never looks at the command object, so any instance will do. */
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
