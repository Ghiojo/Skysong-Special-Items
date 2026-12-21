package org.skysongdev.skysongitems.commands.books;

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

public class SetRightClickBook implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        Player player = (Player) commandSender;
        ItemStack item = player.getInventory().getItemInMainHand();
        try{
            item.getItemMeta().getLore();
        }catch(Exception e){
            getPlugin().getMessages().send(commandSender, "common-error-please-hold-item-hand");
            return true;
        }


        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();

        if(!container.has(ItemKeys.BOUND_BOOK, PersistentDataType.INTEGER)){
            getPlugin().getMessages().send(commandSender, "common-error-item-has-no-book");
            return true;
        }

        if(container.has(ItemKeys.RIGHT_CLICKABLE, PersistentDataType.BOOLEAN)){
            if(container.get(ItemKeys.RIGHT_CLICKABLE, PersistentDataType.BOOLEAN)){
                container.set(ItemKeys.RIGHT_CLICKABLE, PersistentDataType.BOOLEAN, false);
                getPlugin().getMessages().send(player, "set-right-click-book-disabled");
            }else{
                container.set(ItemKeys.RIGHT_CLICKABLE, PersistentDataType.BOOLEAN, true);
                getPlugin().getMessages().send(player, "set-right-click-book-enabled");
            }
        } else{
            container.set(ItemKeys.RIGHT_CLICKABLE, PersistentDataType.BOOLEAN, true);
            getPlugin().getMessages().send(player, "set-right-click-book-enabled");
        }

        item.setItemMeta(meta);

        return true;
    }
}
