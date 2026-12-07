package org.skysongdev.skysongitems.commands.custommodeldata;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.function.Consumer;

/** Runs {@code /si cmd} for a player holding an item whose custom model data the tests can read back. */
abstract class CustomModelDataTestBase extends MockBukkitTest {
    protected PlayerMock player;

    @BeforeEach
    void setUpPlayer() {
        // The messages are built with the plugin's MiniMessage instance.
        loadTestPlugin();
        player = server.addPlayer();
    }

    /** Puts an item in the player's main hand, with custom model data set up by {@code setUp}. */
    protected void holdItemWith(Consumer<CustomModelDataComponent> setUp) {
        ItemStack item = new ComponentKeepingItem();
        ItemMeta meta = item.getItemMeta();
        CustomModelDataComponent component = meta.getCustomModelDataComponent();
        setUp.accept(component);
        meta.setCustomModelDataComponent(component);
        item.setItemMeta(meta);
        player.getInventory().setItemInMainHand(item);
    }

    /** Puts an item without custom model data in the player's main hand. */
    protected void holdPlainItem() {
        player.getInventory().setItemInMainHand(new ComponentKeepingItem());
    }

    /** Runs {@code /si cmd} with the given arguments, as the player. */
    protected void runCmd(String... args) {
        new CustomModelDataCommand().onCommand(player, new StubCommand(), "si", args);
    }

    protected CustomModelDataComponent heldComponent() {
        return player.getInventory().getItemInMainHand().getItemMeta().getCustomModelDataComponent();
    }

    protected boolean heldItemHasComponent() {
        return player.getInventory().getItemInMainHand().getItemMeta().hasCustomModelDataComponent();
    }

    /** The next chat message the player got, as plain text, or null when there is none. */
    protected String nextPlainMessage() {
        Component message = player.nextComponentMessage();
        return message == null ? null : PlainTextComponentSerializer.plainText().serialize(message);
    }

    /** The commands never look at the command object, so any instance will do. */
    protected static final class StubCommand extends Command {
        StubCommand() {
            super("si");
        }

        @Override
        public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
            return true;
        }
    }
}
