package org.skysongdev.skysongitems.commands.books;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.skysongdev.skysongitems.database.BookQueries;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class DeleteBook implements CommandExecutor {
    private final BookQueries bookQueries;

    public DeleteBook(BookQueries bookQueries) {
        this.bookQueries = bookQueries;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        int id;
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

        bookQueries.submit(books -> {
                    books.delete(id);
                    return null;
                },
                ignored -> sendDeleted(commandSender, id),
                e -> {
                    getPlugin().getMessages().send(commandSender, "delete-book-error-cannot-find-book-with");
                    e.printStackTrace();
                    // The deletion message has always followed the error too.
                    sendDeleted(commandSender, id);
                });
        return true;
    }

    private static void sendDeleted(CommandSender commandSender, int id) {
        getPlugin().getMessages().send(commandSender, "delete-book-book-with-id-has",
                Placeholder.unparsed("id", String.valueOf(id)));
    }
}
