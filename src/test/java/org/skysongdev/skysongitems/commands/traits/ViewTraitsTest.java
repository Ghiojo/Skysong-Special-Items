package org.skysongdev.skysongitems.commands.traits;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** /si trait view, with the bundled "test" trait (category Weapon) and a trait list of weapons. */
class ViewTraitsTest extends MockBukkitTest {
    private SkysongItems plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        plugin = MockBukkit.load(SkysongItems.class);
        FileConfiguration config = plugin.getConfig();
        config.set("traits.weapon_traits.type", "traitlist");
        config.set("traits.weapon_traits.traittype", "Weapon");
        config.set("traits.weapon_traits.item", "PAPER");
        config.set("traits.weapon_traits.name", "Weapon traits");
        config.set("traits.weapon_traits.categories", List.of("Weapon"));
        plugin.getTraitRegistry().load(config, plugin.getLogger());
        player = server.addPlayer();
    }

    private List<String> view(String traits) {
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        ItemData data = ItemData.from(meta);
        data.setLoreSections(List.of("physical", "functional", "skill"));
        data.setTraitsText(traits);
        item.setItemMeta(meta);
        player.getInventory().setItemInMainHand(item);
        new ViewTraits().onCommand(player, null, "si", new String[0]);
        List<String> messages = new ArrayList<>();
        for (Component message = player.nextComponentMessage(); message != null; message = player.nextComponentMessage()) {
            messages.add(PlainTextComponentSerializer.plainText().serialize(message));
        }
        return messages;
    }

    @Test
    void traitListsAreLeftOut() {
        assertEquals(List.of("Weapon", "Test"), view("test;weapon_traits"));
    }

    @Test
    void anItemWhoseOnlyTraitsAreListsHasNoneToView() {
        assertEquals(List.of("This item has no traits!"), view("weapon_traits"));
    }
}
