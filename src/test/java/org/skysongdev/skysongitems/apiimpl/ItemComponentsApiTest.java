package org.skysongdev.skysongitems.apiimpl;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.api.ItemComponents;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.api.event.ItemChangeCause;
import org.skysongdev.skysongitems.api.event.ItemComponentChangeEvent;
import org.skysongdev.skysongitems.components.SavedComponents;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.testsupport.RecordedItemEvents;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.SkysongItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vanilla item components through {@code components()} and {@code detached().components()}. */
class ItemComponentsApiTest extends MockBukkitTest {
    private SkysongItemsApi api;
    private ItemComponents components;

    @BeforeEach
    void enablePlugin() {
        loadTestPlugin();
        api = SkysongItemsApi.get();
        components = api.components();
    }

    private static ItemStack skysongItem() {
        ItemStack item = new ItemStack(Material.STICK);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        ItemData.from(meta).setLoreSections(List.of("physical", "functional", "skill"));
        item.setItemMeta(meta);
        return item;
    }

    @Test
    void aSetComponentIsReadBackAndFiresAnEventNamingTheHolder() {
        PlayerMock player = server.addPlayer();
        ItemStack item = skysongItem();
        RecordedItemEvents events = RecordedItemEvents.listenOn(server);

        components.set(player, item, "Max_Stack_Size", "16");

        assertEquals(16, item.getData(DataComponentTypes.MAX_STACK_SIZE));
        assertEquals(Optional.of("16"), components.get(item, "max_stack_size"));
        ItemComponentChangeEvent event = events.componentChanges().getFirst();
        assertEquals(1, events.componentChanges().size());
        assertSame(player, event.getHolder());
        assertEquals(ItemChangeCause.API, event.getCause());
        assertEquals("max_stack_size", event.getComponentId());
        assertNull(event.getOldValue());
        assertEquals(new ItemComponentChangeEvent.Value("16", List.of()), event.getNewValue());
    }

    @Test
    void settingFoodFiresAnEventForTheConsumableItAdds() {
        ItemStack item = skysongItem();
        RecordedItemEvents events = RecordedItemEvents.listenOn(server);

        components.set(item, "food", "nutrition=4 saturation=2.5");

        assertEquals(List.of("consumable", "food"),
                events.componentChanges().stream().map(ItemComponentChangeEvent::getComponentId).sorted().toList());
    }

    @Test
    void entryEditsAreReadBackAndTheEventCarriesTheEntries() {
        ItemStack item = skysongItem();
        components.set(item, "consumable", "seconds=1");
        RecordedItemEvents events = RecordedItemEvents.listenOn(server);

        components.addEntry(item, "consumable", "clear_all");

        assertEquals(List.of("clear_all"), components.entries(item, "consumable"));
        ItemComponentChangeEvent event = events.componentChanges().getFirst();
        assertEquals(List.of(), event.getOldValue().entries());
        assertEquals(List.of("clear_all"), event.getNewValue().entries());
        components.removeEntry(item, "consumable", 1);
        assertEquals(List.of(), components.entries(item, "consumable"));
    }

    @Test
    void aValueTheCommandWouldRefuseIsRefused() {
        ItemStack item = skysongItem();

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                () -> components.set(item, "max_stack_size", "500"));

        assertTrue(refused.getMessage().contains("max_stack_size takes"));
        assertThrows(IllegalArgumentException.class, () -> components.get(item, "custom_name"));
    }

    @Test
    void onlyTheDetachedViewWritesToAPlainItemAndItFiresNothing() {
        ItemStack plain = new ItemStack(Material.STICK);
        RecordedItemEvents events = RecordedItemEvents.listenOn(server);

        assertThrows(IllegalArgumentException.class, () -> components.set(plain, "glider", ""));
        api.detached().components().set(plain, "glider", "");

        assertTrue(plain.hasData(DataComponentTypes.GLIDER));
        assertTrue(events.componentChanges().isEmpty());
    }

    @Test
    void aTemplateListsTheComponentsItsItemsGet() {
        SkysongItem saved = new SkysongItem("Wand", new ArrayList<>(List.of("physical")), "STICK", null, "", "", Map.of())
                .withComponents(new SavedComponents(Map.of("max_stack_size", "4"), Map.of(), List.of("rarity")));

        assertEquals(Map.of("max_stack_size", "4", "rarity", ItemComponents.REMOVED),
                new SkysongItemTemplate(saved).components());
    }
}
