package org.skysongdev.skysongitems.commands.books;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.utils.ItemKeys;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class ViewExtendedLore implements CommandExecutor {
    private final OpenBook openBook;

    public ViewExtendedLore(OpenBook openBook) {
        this.openBook = openBook;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        Player player = (Player) commandSender;
        ItemStack item = player.getInventory().getItemInMainHand();
        try{
            item.getItemMeta().getLore();
        }catch(Exception e){
            getPlugin().getMessages().send(commandSender, "view-extended-lore-error-please-hold-item-main");
            return true;
        }
        if(!item.getItemMeta().getPersistentDataContainer().has(ItemKeys.BOUND_BOOK, PersistentDataType.INTEGER)){
            getPlugin().getMessages().send(commandSender, "view-extended-lore-item-doesnt-have-extended");
            return true;
        }
        if(item.getItemMeta().getPersistentDataContainer().has(ItemKeys.DM_ONLY, PersistentDataType.BOOLEAN) && item.getItemMeta().getPersistentDataContainer().get(ItemKeys.DM_ONLY, PersistentDataType.BOOLEAN)){
            if(!commandSender.hasPermission("skysongspecialitems.dm")){
                getPlugin().getMessages().send(commandSender, "common-no-permission-to-view-lore");
                return true;
            }
        }
        int idToOpen = item.getItemMeta().getPersistentDataContainer().get(ItemKeys.BOUND_BOOK, PersistentDataType.INTEGER);
        String[] args = {String.valueOf(idToOpen)};
        openBook.onCommand(commandSender, command, s, args);

        return true;
    }
}
