package org.skysongdev.skysongitems.commands.misc;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class SetItemModel implements CommandExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        if(strings.length < 2){
            getPlugin().getMessages().send(commandSender, "set-item-model-usage");
            return true;
        }
        if(!(commandSender instanceof Player)){
            getPlugin().getMessages().send(commandSender, "set-item-model-command-can-only-used-by");
            return true;
        }
        Player player = (Player) commandSender;
        if(player.getInventory().getItemInMainHand() == null || player.getInventory().getItemInMainHand().getType().isAir()) {
            getPlugin().getMessages().send(player, "common-must-hold-item-main-hand-command");
            return true;
        }

        ItemMeta meta = player.getInventory().getItemInMainHand().getItemMeta();
        meta.setItemModel(new NamespacedKey(strings[0], strings[1]));
        player.getInventory().getItemInMainHand().setItemMeta(meta);

        getPlugin().getMessages().send(player, "set-item-model-item-model-set-successfully",
                Placeholder.unparsed("namespace", strings[0]),
                Placeholder.unparsed("value", strings[1]));

        return true;
    }
}
