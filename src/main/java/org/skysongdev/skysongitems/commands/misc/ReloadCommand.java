package org.skysongdev.skysongitems.commands.misc;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.SkysongItems;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class ReloadCommand implements CommandExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        Player player = (Player) commandSender;

        if (!player.hasPermission("skysongitems.reload")) {
            getPlugin().getMessages().send(player, "reload-dont-have-permission-use");
            return true;
        }
        getPlugin().reloadConfig();
        getPlugin().reloadMessages();
        getPlugin().reloadScoops();

        getPlugin().reloadRegistries();
        getPlugin().getMaterialPermissions().load(getPlugin().getDataFolder(), getPlugin().getLogger());

        getPlugin().getMessages().send(player, "reload-config-reloaded");
        // Reload item files
        SkysongItems.getPlugin().fixFilePaths();


        return true;
    }
}
