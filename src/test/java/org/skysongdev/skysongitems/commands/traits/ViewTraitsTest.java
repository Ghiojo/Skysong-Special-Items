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
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        SkysongItems plugin = loadTestPlugin();
        FileConfiguration config = plugin.getConfig();
        config.set("traits.weapon_traits.type", "traitlist");
        config.set("traits.weapon_traits.traittype", "Weapon");
        config.set("traits.weapon_traits.item", "PAPER");
        config.set("traits.weapon_traits.name", "Weapon traits");
        config.set("traits.weapon_traits.categories", List.of("Weapon"));
        config.set("traits.secret.type", "base");
        config.set("traits.secret.traittype", "Weapon");
        config.set("traits.secret.item", "PAPER");
        config.set("traits.secret.name", "Secret");
        config.set("traits.secret.hidden", true);
        player = server.addPlayer();
    }

    private void loadTraits(boolean listsHidden) {
        SkysongItems plugin = SkysongItems.getPlugin();
        FileConfiguration config = plugin.getConfig();
        if (!listsHidden) {
            config.set("traits.weapon_traits.hidden", false);
        }
        plugin.getTraitRegistry().load(config, plugin.getLogger());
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
    void hiddenTraitsAndTraitListsAreLeftOut() {
        loadTraits(true);
        assertEquals(List.of("Weapon", "Test"), view("test;secret;weapon_traits"));
    }

    @Test
    void anItemWhoseOnlyTraitsAreHiddenHasNoneToView() {
        loadTraits(true);
        assertEquals(List.of("This item has no traits!"), view("secret;weapon_traits"));
    }

    @Test
    void aTraitListThatIsNotHiddenIsShown() {
        loadTraits(false);
        assertEquals(List.of("Weapon", "Test, Weapon traits"), view("test;weapon_traits"));
    }
}
