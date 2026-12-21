package org.skysongdev.skysongitems.commands.traits;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.commands.timer.LaterEdits;
import org.skysongdev.skysongitems.commands.timer.TimingArgs;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemEditor;

import java.util.ArrayList;
import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class RemoveTrait implements TabExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        if (!(commandSender instanceof Player)) {
            getPlugin().getMessages().send(commandSender, "common-players-only-plain");
            return true;
        }
        Player player = (Player) commandSender;

        if(strings.length < 1){
            getPlugin().getMessages().send(player, "remove-trait-usage");
            return true;
        }
        TimingArgs timing = TimingArgs.readOrRefuse(player, strings, 1, false);
        if (timing == null) {
            return true;
        }

        ItemStack itemInMainHand = player.getInventory().getItemInMainHand();
        if (itemInMainHand.getType().isAir()) {
            getPlugin().getMessages().send(player, "common-must-hold-item-main-hand");
            return true;
        }

        if(!getPlugin().getTraitRegistry().contains(strings[0])){
            getPlugin().getMessages().send(player, "common-invalid-trait");
            return true;
        }

        // The updater may replace the held item, so edit the one it leaves in the hand.
        getPlugin().getUpdater().UpdateItem(player);
        ItemStack updatedItem = player.getInventory().getItemInMainHand();

        if (timing.isLater()) {
            LaterEdits.schedule(player, updatedItem, timing, BuiltInTimerActions.REMOVE_TRAIT, strings[0], null);
            return true;
        }
        removeNow(player, updatedItem, strings[0], timing);
        return true;
    }

    /** Removes the trait now and, for a time on its own, stores adding it back. */
    private static void removeNow(Player player, ItemStack item, String traitId, TimingArgs timing) {
        ItemEditor.Result result = getPlugin().getItemEditor().forCommand(player).removeTrait(item, traitId);
        String failure = failureMessage(result);
        if (failure != null) {
            getPlugin().getMessages().send(player, failure);
            return;
        }
        player.updateInventory();
        getPlugin().getMessages().send(player, "remove-trait-trait-removed-successfully");
        if (timing.isTimed()) {
            LaterEdits.undoLater(player, item, timing, BuiltInTimerActions.ADD_TRAIT, traitId, null);
        }
    }

    /** The key of the message telling the player why the trait couldn't be removed, or null when it was. */
    private static @Nullable String failureMessage(ItemEditor.Result result) {
        return switch (result) {
            case NO_TRAITS -> "remove-trait-no-traits";
            case MISSING -> "remove-trait-missing";
            default -> null;
        };
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        if (strings.length > 1) {
            return TimingArgs.suggestions(strings, 1);
        }
        ArrayList<String> traits = new ArrayList<>();
        Player player = (Player) commandSender;
        if(player.getInventory().getItemInMainHand().getType().isAir())
            return List.of("NO ITEM IN MAIN HAND");
        ItemMeta meta = player.getInventory().getItemInMainHand().getItemMeta();

        ItemData data = ItemData.from(meta);
        if(!data.hasTraits())
            return List.of();

        for(String trait : data.getTraits()){
            if(trait.toLowerCase().startsWith(strings[0].toLowerCase())){
                traits.add(trait);
            }
        }
        return traits;
    }
}
