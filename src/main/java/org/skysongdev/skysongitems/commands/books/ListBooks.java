package org.skysongdev.skysongitems.commands.books;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.skysongdev.skysongitems.database.BookDescriptionRepository;
import org.skysongdev.skysongitems.database.BookDescriptions;
import org.skysongdev.skysongitems.database.BookQueries;

import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class ListBooks implements CommandExecutor {
    private final BookQueries bookQueries;

    public ListBooks(BookQueries bookQueries) {
        this.bookQueries = bookQueries;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        int index = 1;
        if(strings.length > 0) {
            try {
                if (strings != null)
                    index = Integer.parseInt(strings[0]);
            } catch (NumberFormatException e) {
                getPlugin().getMessages().send(commandSender, "common-error-id-must-numerical");
                return true;
            }
        }

        int page = index;
        bookQueries.submit(BookDescriptionRepository::listAll,
                books -> sendPage(commandSender, books, page),
                e -> {
                    getPlugin().getMessages().send(commandSender, "common-error-theres-sql-error");
                    e.printStackTrace();
                });
        return true;
    }

    private static void sendPage(CommandSender commandSender, List<BookDescriptions> books, int index) {
        if(books.isEmpty()){
            getPlugin().getMessages().send(commandSender, "list-books-there-are-no-books-on");
            return;
        }

        getPlugin().getMessages().send(commandSender, "list-books-list-set-10-books-number",
                Placeholder.unparsed("index", String.valueOf(index)));
        getPlugin().getMessages().send(commandSender, "list-books-divider");
        if(10 * (index-1) > books.size()){
            getPlugin().getMessages().send(commandSender, "list-books-there-are-no-books-set");
        }
        int end = 10 * (index-1) + 10;
        for(int i = 10 * (index-1); i < books.size() && i < end; i++){
            getPlugin().getMessages().send(commandSender, "list-books-entry",
                    Placeholder.unparsed("name", String.valueOf(books.get(i).getName())),
                    Placeholder.unparsed("id", String.valueOf(books.get(i).getId())));
        }
        getPlugin().getMessages().send(commandSender, "list-books-view-more-books-type-si",
                Placeholder.unparsed("number", String.valueOf((index + 1))));
    }
}
