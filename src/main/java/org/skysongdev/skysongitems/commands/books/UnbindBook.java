package org.skysongdev.skysongitems.commands.books;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.skysongdev.skysongitems.utils.ItemKeys;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class UnbindBook implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        Player player = (Player) commandSender;
        ItemStack item = player.getInventory().getItemInMainHand();


        try{
            item.getItemMeta().getLore();
        }catch(Exception e){
            getPlugin().getMessages().send(commandSender, "common-error-please-hold-item-wish");
            return true;
        }
        ItemMeta buffer = item.getItemMeta();
        PersistentDataContainer itemDataContainer = buffer.getPersistentDataContainer();
        if(!itemDataContainer.has(ItemKeys.BOUND_BOOK)){
            getPlugin().getMessages().send(commandSender, "unbind-book-error-item-does-not-have");
            return true;
        }
        itemDataContainer.remove(ItemKeys.BOUND_BOOK);
        if(itemDataContainer.has(ItemKeys.RIGHT_CLICKABLE))
            itemDataContainer.remove(ItemKeys.RIGHT_CLICKABLE);
        if(itemDataContainer.has(ItemKeys.DM_ONLY))
            itemDataContainer.remove(ItemKeys.DM_ONLY);
        item.setItemMeta(buffer);
        getPlugin().getMessages().send(commandSender, "unbind-book-bound-books-cleared-from-item");
        return true;
    }
}
