package org.skysongdev.skysongitems.commands.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.api.event.ItemChangeCause;
import org.skysongdev.skysongitems.api.event.ItemComponentChangeEvent;
import org.skysongdev.skysongitems.testsupport.DataKeepingItem;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.testsupport.RecordedItemEvents;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Tests what {@code /si component} does to the held item and what it tells the player. */
class ComponentCommandTest extends MockBukkitTest {
    private final ComponentCommand command = new ComponentCommand();
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        loadTestPlugin();
        player = server.addPlayer();
        player.getInventory().setItemInMainHand(new DataKeepingItem(Material.APPLE));
    }

    private void run(String... args) {
        command.onCommand(player, new StubCommand(), "si", args);
    }

    private String nextMessage() {
        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }

    private ItemStack held() {
        return player.getInventory().getItemInMainHand();
    }

    @Test
    void setPutsTheComponentOnTheHeldItem() {
        run("set", "max_stack_size", "16");

        assertEquals(16, held().getData(DataComponentTypes.MAX_STACK_SIZE));
        assertEquals("[SkysongItems] max_stack_size set to 16.", nextMessage());
    }

    @Test
    void anEditFiresAnEventNamingThePlayerAndTheCommand() {
        RecordedItemEvents events = RecordedItemEvents.listenOn(server);

        run("set", "rarity", "epic");

        ItemComponentChangeEvent event = events.componentChanges().getFirst();
        assertEquals(1, events.componentChanges().size());
        assertSame(player, event.getHolder());
        assertEquals(ItemChangeCause.COMMAND, event.getCause());
        assertEquals(new ItemComponentChangeEvent.Value("epic", List.of()), event.getNewValue());
    }

    @Test
    void aWrongValueIsRefusedAndTheItemKeptAsItWas() {
        run("set", "max_stack_size", "100");

        assertEquals("[SkysongItems] max_stack_size takes a whole number from 1 to 99", nextMessage());
        assertEquals(64, held().getMaxStackSize());
    }

    @Test
    void removeTakesTheComponentOff() {
        run("set", "rarity", "epic");
        nextMessage();

        run("remove", "rarity");

        assertFalse(held().hasData(DataComponentTypes.RARITY));
        assertEquals("[SkysongItems] rarity removed from the item.", nextMessage());
    }

    @Test
    void viewListsTheChangedComponents() {
        run("set", "unbreakable");
        nextMessage();

        run("view");

        assertEquals("[SkysongItems] Components changed on this item:", nextMessage());
        assertEquals(" - unbreakable: on", nextMessage());
    }

    @Test
    void entriesAreAddedListedAndShownInView() {
        run("entry", "add", "consumable", "apply", "speed", "30");
        assertEquals("[SkysongItems] Added to consumable: apply speed 30 1 chance=1", nextMessage());

        run("view");

        assertEquals("[SkysongItems] Components changed on this item:", nextMessage());
        assertEquals(" - consumable: seconds=1.6 animation=eat sound=minecraft:entity.generic.eat particles=true",
                nextMessage());
        assertEquals("     1. apply speed 30 1 chance=1", nextMessage());
    }

    @Test
    void settingFoodSaysAConsumableWasAdded() {
        run("set", "food", "nutrition=4");

        assertEquals("[SkysongItems] food set to nutrition=4 saturation=0 always_eat=false.", nextMessage());
        assertEquals("Food only works on consumable items, so a default consumable was added (1.6 seconds, eat).",
                nextMessage());
    }

    @Test
    void viewOnAnUnchangedItemSaysSo() {
        run("view");

        assertEquals("[SkysongItems] This item uses its material's default components.", nextMessage());
    }

    @Test
    void listShowsWhatEachComponentTakes() {
        run("list");

        assertEquals("[SkysongItems] Editable components:", nextMessage());
        assertEquals(" - max_stack_size: a whole number from 1 to 99", nextMessage());
    }

    @Test
    void aMissingComponentShowsTheUsage() {
        run("set");

        assertEquals("[SkysongItems] Usage: /si component (set|reset|remove) (component) [value] | view | list"
                + " | entry (add|remove|list) (component) ...", nextMessage());
    }

    @Test
    void anEmptyHandIsExplained() {
        player.getInventory().setItemInMainHand(null);

        run("set", "unbreakable");

        assertEquals("[SkysongItems] Hold the item you want to edit in your main hand.", nextMessage());
    }

    @Test
    void tabCompletionOffersComponentsThenTheirValues() {
        assertEquals(List.of("max_stack_size", "max_damage"), complete("set", "max"));
        assertEquals(List.of("stab"), complete("set", "swing_animation", "st"));
        assertEquals(List.of("vibrations="), complete("set", "use_effects", "speed=0.5", "v"));
        assertEquals(List.of(), complete("view", ""));
        assertEquals(List.of("consumable"), complete("entry", "add", "con"));
        assertEquals(List.of("teleport"), complete("entry", "add", "consumable", "tel"));
    }

    private List<String> complete(String... args) {
        return command.onTabComplete(player, new StubCommand(), "si", args);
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
