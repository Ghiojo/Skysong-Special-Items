package org.skysongdev.skysongitems.commands.misc;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemFactory;
import org.skysongdev.skysongitems.utils.SkysongItem;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;

import java.io.File;
import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class LoadItem implements TabExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        if(strings.length == 0){
            getPlugin().getMessages().send(commandSender, "load-item-usage");
            return true;
        }
        if(!commandSender.hasPermission("skysongitems.load")) {
            getPlugin().getMessages().send(commandSender, "common-no-permission");
            return true;
        }
        if(!(commandSender instanceof Player)){
            getPlugin().getMessages().send(commandSender, "common-players-only");
            return true;
        }
        Player player = (Player) commandSender;

        if(!Constants.itemFileNames.contains(strings[0])) {
            getPlugin().getMessages().send(player, "load-item-item-not-found");
            return true;
        }
        if(player.getInventory().firstEmpty() == -1) {
            getPlugin().getMessages().send(player, "load-item-inventory-full");
            return true;
        }
        File itemFile;
        try{
            itemFile = new File(ItemTemplateRepository.generatedItemsFolder(), strings[0] + ".yml");
        }catch (Exception e) {
            getPlugin().getMessages().send(player, "load-item-error-loading-item",
                    Placeholder.parsed("message", String.valueOf(e.getMessage())));
            return true;
        }

        SkysongItem item = ItemTemplateRepository.load(itemFile);

        player.getInventory().addItem(ItemFactory.create(item));

        getPlugin().getMessages().send(player, "load-item-item-loaded-successfully");

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        return Constants.itemFileNames.stream()
                .filter(itemName -> itemName.startsWith(strings[0]))
                .toList();
    }
}
