package org.skysongdev.skysongitems.commands.books;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.database.BookDescriptions;
import org.skysongdev.skysongitems.database.BookQueries;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class SaveBook implements CommandExecutor {
    private final BookQueries bookQueries;

    public SaveBook(BookQueries bookQueries) {
        this.bookQueries = bookQueries;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        Player player = (Player) commandSender;

        ItemStack item = player.getInventory().getItemInMainHand();
        BookDescriptions bookDescriptions;

        if(item.getType() == Material.WRITTEN_BOOK){
            bookDescriptions = new BookDescriptions(item);
        } else{
            getPlugin().getMessages().send(commandSender, "common-error-please-hold-written-book");
            return true;
        }
        // Both queries run in one task, so no other book can be saved between the insert and reading its id.
        bookQueries.submit(books -> {
                    books.create(bookDescriptions);
                    return books.findLatestId();
                },
                bookSaveID -> getPlugin().getMessages().send(commandSender, "save-book-book-has-been-saved",
                        Placeholder.unparsed("book_save_id", String.valueOf(bookSaveID))),
                e -> {
                    getPlugin().getMessages().send(commandSender, "common-error-something-went-wrong-when");
                    e.printStackTrace();
                });
        return true;
    }
}
