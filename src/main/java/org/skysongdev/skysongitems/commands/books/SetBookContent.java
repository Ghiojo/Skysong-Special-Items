package org.skysongdev.skysongitems.commands.books;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.database.BookDescriptions;
import org.skysongdev.skysongitems.database.BookQueries;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class SetBookContent implements CommandExecutor {
    private final BookQueries bookQueries;

    public SetBookContent(BookQueries bookQueries) {
        this.bookQueries = bookQueries;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        int id;
        Player player = (Player) commandSender;

        ItemStack item = player.getInventory().getItemInMainHand();
        BookDescriptions bookDescriptions;

        try{
            id = Integer.parseInt(strings[0]);
        } catch (NumberFormatException e){
            getPlugin().getMessages().send(commandSender, "common-error-id-must-numerical");
            return true;
        }

        if(item.getType() == Material.WRITTEN_BOOK){
            bookDescriptions = new BookDescriptions(item);
        } else{
            getPlugin().getMessages().send(commandSender, "common-error-please-hold-written-book");
            return true;
        }
        bookDescriptions.setId(id);
        bookQueries.submit(books -> {
                    books.update(bookDescriptions);
                    return null;
                },
                ignored -> getPlugin().getMessages().send(commandSender, "set-book-content-book-has-been-edited"),
                e -> getPlugin().getMessages().send(commandSender, "common-error-something-went-wrong-when"));
        return true;
    }
}
