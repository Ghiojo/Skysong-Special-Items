package org.skysongdev.skysongitems.commands.misc;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.CommandExecutor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.testsupport.FakeCraftEngine;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemFactory;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;
import org.skysongdev.skysongitems.utils.SkysongItem;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that {@code /si saveitem} keeps the held item's CraftEngine furniture id, and that
 * {@code /si loaditem} and the API's templates give it back.
 */
class SavedFurnitureIdTest extends MockBukkitTest {
    private static final String TABLE_ID = "skysong:oak_table";
    private static final String SAVED_ID = "oak_table";

    private final FakeCraftEngine craftEngine = new FakeCraftEngine().load(TABLE_ID);

    private PlayerMock playerHolding(SkysongItems plugin, ItemStack item) {
        PlayerMock player = server.addPlayer();
        player.addAttachment(plugin, "skysongitems.save", true);
        player.addAttachment(plugin, "skysongitems.load", true);
        player.getInventory().setItemInMainHand(item);
        return player;
    }

    private static ItemStack table() {
        ItemStack item = new ItemStack(Material.OAK_PLANKS);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, "Oak Table");
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        ItemData.from(meta).setLoreSections(List.of("Sturdy oak", "", ""));
        item.setItemMeta(meta);
        return item;
    }

    private static void run(CommandExecutor executor, SkysongItems plugin, PlayerMock player,
                            String... args) {
        executor.onCommand(player, Objects.requireNonNull(plugin.getCommand("transform")), "si", args);
    }

    private static String nextPlainMessage(PlayerMock player) {
        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }

    @Test
    void aSavedFurnitureItemLoadsBackAsThatFurniture() {
        SkysongItems plugin = loadTestPlugin(craftEngine);
        PlayerMock player = playerHolding(plugin, craftEngine.withId(table(), TABLE_ID));
        run(new SaveItem(), plugin, player, "/", SAVED_ID, "-o");
        player.getInventory().clear();

        run(new LoadItem(), plugin, player, SAVED_ID);

        ItemStack loaded = Objects.requireNonNull(player.getInventory().getItem(0));
        assertEquals(Optional.of(TABLE_ID), craftEngine.idOf(loaded));
        assertEquals(Optional.of(TABLE_ID), SkysongItemsApi.get().templates().snapshot(loaded).furnitureId());
    }

    @Test
    void savingAnIdCraftEngineHasNotLoadedWarnsButSavesIt() {
        SkysongItems plugin = loadTestPlugin(craftEngine);
        PlayerMock player = playerHolding(plugin, craftEngine.withId(table(), "skysong:not_configured"));

        run(new SaveItem(), plugin, player, "/", SAVED_ID, "-o");

        nextPlainMessage(player);
        assertEquals("[SkysongItems] CraftEngine has no item skysong:not_configured loaded; the id was saved anyway.",
                nextPlainMessage(player));
        assertEquals("skysong:not_configured", YamlConfiguration.loadConfiguration(savedFile()).getString("furniture"));
    }

    @Test
    void withoutCraftEngineTheSavedIdIsKeptButLeftOffTheItemsMade() throws IOException {
        loadTestPlugin();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", "Oak Table");
        yaml.set("type", Material.OAK_PLANKS.name());
        yaml.set("lore", List.of("Sturdy oak", "", ""));
        yaml.set("furniture", TABLE_ID);
        yaml.save(savedFile());

        SkysongItem template = ItemTemplateRepository.load(savedFile());
        ItemStack made = ItemFactory.create(template);

        assertEquals(TABLE_ID, template.getFurnitureId());
        assertTrue(craftEngine.idOf(made).isEmpty());
    }

    private static File savedFile() {
        return new File(ItemTemplateRepository.generatedItemsFolder(), SAVED_ID + ".yml");
    }
}
