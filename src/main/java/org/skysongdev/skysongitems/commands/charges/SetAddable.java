package org.skysongdev.skysongitems.commands.charges;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.utils.ItemEditor;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class SetAddable implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        Player player = (Player) commandSender;
        ItemStack item = player.getInventory().getItemInMainHand();
        if(item == null || item.getType() == Material.AIR){
            getPlugin().getMessages().send(commandSender, "common-please-hold-item-wish-lore");
            return true;
        }
        ItemEditor editor = getPlugin().getItemEditor().forCommand(player);
        if(ItemEditor.Result.NOT_CHARGED.equals(editor.toggleChargeAdding(item))){
            getPlugin().getMessages().send(commandSender, "common-item-doesnt-use-charges");
            return true;
        }

        if (editor.canAddCharges(item)) {
            getPlugin().getMessages().send(commandSender, "set-addable-enabled");
        } else {
            getPlugin().getMessages().send(commandSender, "set-addable-disabled");
        }
        return true;
    }
}
