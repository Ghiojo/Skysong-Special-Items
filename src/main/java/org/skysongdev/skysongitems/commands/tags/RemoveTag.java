package org.skysongdev.skysongitems.commands.tags;

import org.bukkit.NamespacedKey;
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
import org.skysongdev.skysongitems.utils.ItemEditor;

import java.util.ArrayList;
import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class RemoveTag implements TabExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        if (!(commandSender instanceof Player)) {
            getPlugin().getMessages().send(commandSender, "common-players-only-plain");
            return true;
        }
        Player player = (Player) commandSender;

        if(strings.length < 1){
            getPlugin().getMessages().send(player, "remove-tag-usage");
            return true;
        }
        TimingArgs timing = TimingArgs.readOrRefuse(player, strings, 1, true);
        if (timing == null) {
            return true;
        }

        ItemStack itemInMainHand = player.getInventory().getItemInMainHand();
        if (itemInMainHand.getType().isAir()) {
            getPlugin().getMessages().send(player, "common-must-hold-item-main-hand");
            return true;
        }

        if(!getPlugin().getTagRegistry().contains(strings[0])){
            getPlugin().getMessages().send(player, "remove-tag-invalid-tag");
            return true;
        }

        // The updater may replace the held item, so edit the one it leaves in the hand.
        getPlugin().getUpdater().UpdateItem(player);
        ItemStack updatedItem = player.getInventory().getItemInMainHand();

        if (timing.isLater()) {
            LaterEdits.schedule(player, updatedItem, timing, BuiltInTimerActions.REMOVE_TAG, strings[0], null);
            return true;
        }
        if(ItemEditor.Result.MISSING.equals(getPlugin().getItemEditor().forCommand(player).removeTag(updatedItem, strings[0]))){
            getPlugin().getMessages().send(player, "remove-tag-item-does-not-have-tag");
            return true;
        }
        getPlugin().syncPermissionItems(player);

        getPlugin().getMessages().send(player, "remove-tag-tag-removed-successfully");

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        if (strings.length > 1) {
            return TimingArgs.suggestions(strings, 1);
        }
        ArrayList<String> tags = new ArrayList<>();
        Player player = (Player) commandSender;
        if(player.getInventory().getItemInMainHand().getType().isAir())
            return List.of("NO ITEM IN MAIN HAND");
        ItemMeta meta = player.getInventory().getItemInMainHand().getItemMeta();

        for(NamespacedKey tag : meta.getPersistentDataContainer().getKeys()){
            if(!getPlugin().getTagRegistry().contains(tag)){
                continue;
            }
            if(tag.getKey().startsWith(strings[0].toLowerCase())){
                tags.add(tag.getKey());
            }
        }
        return tags;
    }
}
