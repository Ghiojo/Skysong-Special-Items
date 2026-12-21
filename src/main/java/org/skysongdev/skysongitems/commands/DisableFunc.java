package org.skysongdev.skysongitems.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.utils.ItemKeys;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class DisableFunc implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {

        Player player = (Player) commandSender;
        ItemStack item = player.getInventory().getItemInMainHand();
        try{
            item.getItemMeta();
        }catch(Exception e){
            getPlugin().getMessages().send(commandSender, "disable-func-error-please-hold-item");
            return true;
        }
        ItemMeta buffer = item.getItemMeta();
        assert buffer != null;
        PersistentDataContainer dataContainer = buffer.getPersistentDataContainer();
        if (dataContainer.has(ItemKeys.DISABLED, PersistentDataType.BOOLEAN)) {
            if(dataContainer.get(ItemKeys.DISABLED, PersistentDataType.BOOLEAN)){
                dataContainer.set(ItemKeys.DISABLED, PersistentDataType.BOOLEAN, false);
                getPlugin().getMessages().send(player, "disable-func-enabled");
            }
            else{
                dataContainer.set(ItemKeys.DISABLED, PersistentDataType.BOOLEAN, true);
                getPlugin().getMessages().send(player, "disable-func-disabled");
            }

        } else {
            dataContainer.set(ItemKeys.DISABLED, PersistentDataType.BOOLEAN, true);
            getPlugin().getMessages().send(player, "disable-func-disabled");
        }
        item.setItemMeta(buffer);

        return true;
    }
}
