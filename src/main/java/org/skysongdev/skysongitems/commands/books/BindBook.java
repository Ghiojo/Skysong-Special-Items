package org.skysongdev.skysongitems.commands.books;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.database.BookQueries;
import org.skysongdev.skysongitems.utils.ItemKeys;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class BindBook implements CommandExecutor {
    private final BookQueries bookQueries;

    public BindBook(BookQueries bookQueries) {
        this.bookQueries = bookQueries;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        int id;
        Player player = (Player) commandSender;
        ItemStack item = player.getInventory().getItemInMainHand();
        if(strings.length < 1){
            getPlugin().getMessages().send(commandSender, "common-error-too-little-arguments");
            return true;
        }
        try{
            id = Integer.parseInt(strings[0]);
        } catch (NumberFormatException e){
            getPlugin().getMessages().send(commandSender, "common-error-id-must-numerical");
            return true;
        }
        try{
            item.getItemMeta().getLore();
        }catch(Exception e){
            getPlugin().getMessages().send(commandSender, "common-error-please-hold-item-wish");
            return true;
        }

        // The item is the one held when the command was sent, even if the player switches items before the lookup ends.
        bookQueries.submit(books -> books.findById(id) != null,
                found -> bindIfFound(player, item, id, found),
                e -> {
                    getPlugin().getMessages().send(commandSender, "common-error-theres-sql-error");
                    e.printStackTrace();
                });
        return true;
    }

    private static void bindIfFound(Player player, ItemStack item, int id, boolean found) {
        if(!player.isOnline()){
            return;
        }
        if(!found){
            getPlugin().getMessages().send(player, "common-error-couldnt-find-book");
            return;
        }
        ItemMeta buffer = item.getItemMeta();
        PersistentDataContainer itemDataContainer = buffer.getPersistentDataContainer();
        itemDataContainer.set(ItemKeys.BOUND_BOOK, PersistentDataType.INTEGER, id);
        item.setItemMeta(buffer);
        getPlugin().getMessages().send(player, "bind-book-book-with-id-bound-successfully",
                Placeholder.parsed("id", String.valueOf(id)));
    }
}
