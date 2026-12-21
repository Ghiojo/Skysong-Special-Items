package org.skysongdev.skysongitems.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class DBReload implements CommandExecutor {


    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        getPlugin().InitializeDatabase(() -> getPlugin().getMessages().send(commandSender, "dbreload-database-reloaded"));
        return true;
    }
}
