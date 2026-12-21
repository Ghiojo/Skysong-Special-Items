package org.skysongdev.skysongitems.commands.timer;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.timer.ItemTimer;
import org.skysongdev.skysongitems.timer.ItemTimerStore;
import org.skysongdev.skysongitems.timer.TimerDescriptions;

import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/** Sends the list of an item's timers, the same for {@code /si timer list} and {@code /timers}. */
final class TimerListing {
    /** The key of the message for an item without timers. */
    static final String NO_TIMERS = "timers-none";

    private TimerListing() {
    }

    /** Lists the item's timers to the receiver, or says it has none. */
    static void send(CommandSender receiver, ItemStack item, TimerDescriptions descriptions) {
        if (item.getType().isAir()) {
            getPlugin().getMessages().send(receiver, "timers-hold-item");
            return;
        }
        List<ItemTimer> timers = ItemTimerStore.read(item.getPersistentDataContainer());
        if (timers.isEmpty()) {
            getPlugin().getMessages().send(receiver, NO_TIMERS);
            return;
        }
        getPlugin().getMessages().send(receiver, timers.size() == 1 ? "timers-header-one" : "timers-header",
                Placeholder.parsed("count", String.valueOf(timers.size())));
        descriptions.describe(timers).forEach(line ->
                getPlugin().getMessages().send(receiver, "timers-entry", Placeholder.parsed("timer", line)));
    }
}
