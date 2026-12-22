package org.skysongdev.skysongitems.commands.custommodeldata;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class ListCustomModelData implements TabExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        if(strings.length < 1){
            getPlugin().getMessages().send(commandSender, "cmd-list-usage");
            return true;
        }
        Player player = (Player) commandSender;

        if(player.getInventory().getItemInMainHand().getType() == org.bukkit.Material.AIR){
            getPlugin().getMessages().send(commandSender, "common-must-holding-item-use-command");
            return true;
        }
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        ItemMeta meta = itemInHand.getItemMeta();

        if(!meta.hasCustomModelDataComponent()){
            getPlugin().getMessages().send(commandSender, "common-item-does-not-have-custom");
            return true;
        }

        switch(strings[0].toLowerCase()){
            case "strings":
                getPlugin().getMessages().send(commandSender, "cmd-list-custom-model-data-strings");
                List<String> cmdStrings = meta.getCustomModelDataComponent().getStrings();
                for(int i = 0; i < cmdStrings.size(); i++){
                    getPlugin().getMessages().send(commandSender, "cmd-list-entry",
                            Placeholder.parsed("number", String.valueOf((i + 1))),
                            Placeholder.parsed("value", String.valueOf(cmdStrings.get(i))));
                }
                break;
            case "floats":
                getPlugin().getMessages().send(commandSender, "cmd-list-custom-model-data-floats");
                List<Float> cmdFloats = meta.getCustomModelDataComponent().getFloats();
                for(int i = 0; i < cmdFloats.size(); i++){
                    getPlugin().getMessages().send(commandSender, "cmd-list-entry",
                            Placeholder.parsed("number", String.valueOf((i + 1))),
                            Placeholder.parsed("value", String.valueOf(cmdFloats.get(i))));
                }
                break;
            case "flags":
                getPlugin().getMessages().send(commandSender, "cmd-list-custom-model-data-flags");
                List<Boolean> cmdFlags = meta.getCustomModelDataComponent().getFlags();
                for(int i = 0; i < cmdFlags.size(); i++){
                    getPlugin().getMessages().send(commandSender, "cmd-list-entry",
                            Placeholder.parsed("number", String.valueOf((i + 1))),
                            Placeholder.parsed("value", String.valueOf(cmdFlags.get(i))));
                }
                break;
            case "colors":
                getPlugin().getMessages().send(commandSender, "cmd-list-custom-model-data-colors");
                List<Color> cmdColors = meta.getCustomModelDataComponent().getColors();
                for(int i = 0; i < cmdColors.size(); i++){
                    getPlugin().getMessages().send(commandSender, "cmd-list-entry",
                            Placeholder.parsed("number", String.valueOf((i + 1))),
                            Placeholder.parsed("value", String.valueOf(cmdColors.get(i))));
                }
                break;
            default:
                getPlugin().getMessages().send(commandSender, "cmd-list-invalid-custom-model-data-type");
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        return List.of("strings", "floats", "flags", "colors");
    }
}
