package org.skysongdev.skysongitems.commands.custommodeldata;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class RemoveCustomModelData implements TabExecutor {
    /** The values the optional last argument may take; true or t removes the position instead of blanking it. */
    private static final List<String> DELETE_FLAGS = List.of("true", "false", "t", "f");

    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        if(strings.length < 2){
            getPlugin().getMessages().send(commandSender, "cmd-remove-usage");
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

        int customModelDataIndex;
        try {
            customModelDataIndex = Integer.parseInt(strings[1]);
        } catch (NumberFormatException e){
            getPlugin().getMessages().send(commandSender, "common-invalid-value-provided-please-enter");
            return true;
        }
        if(customModelDataIndex < 1){
            getPlugin().getMessages().send(commandSender, "common-invalid-value-provided-custom-model");
            return true;
        }

        boolean deletePosition = false;
        if(strings.length == 3){
            String deleteFlag = strings[2].toLowerCase(Locale.ROOT);
            if(!DELETE_FLAGS.contains(deleteFlag)){
                getPlugin().getMessages().send(commandSender, "cmd-remove-invalid-value-provided-if-plan");
                return true;
            }
            deletePosition = deleteFlag.startsWith("t");
        }

        CustomModelDataComponent customModelDataComponent = meta.getCustomModelDataComponent();
        switch(strings[0].toLowerCase()){
            case "strings":
                ArrayList<String> stringList = new ArrayList<>(meta.getCustomModelDataComponent().getStrings());
                if(customModelDataIndex > stringList.size()){
                    getPlugin().getMessages().send(commandSender, "cmd-remove-invalid-value-provided-custom-model");
                    return true;
                }
                if(deletePosition){
                    stringList.remove(customModelDataIndex - 1);
                } else {
                    stringList.set(customModelDataIndex - 1, "");
                }
                customModelDataComponent.setStrings(stringList);
                meta.setCustomModelDataComponent(customModelDataComponent);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-remove-successfully-removed-string-custom-model",
                        Placeholder.parsed("index", String.valueOf(customModelDataIndex)));
                break;
            case "floats":
                ArrayList<Float> floatList = new ArrayList<>(meta.getCustomModelDataComponent().getFloats());
                if(customModelDataIndex > floatList.size()){
                    getPlugin().getMessages().send(commandSender, "cmd-remove-invalid-value-provided-custom-model");
                    return true;
                }
                if(deletePosition){
                    floatList.remove(customModelDataIndex - 1);
                } else {
                    floatList.set(customModelDataIndex - 1, 0f);
                }
                customModelDataComponent.setFloats(floatList);
                meta.setCustomModelDataComponent(customModelDataComponent);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-remove-successfully-removed-float-custom-model",
                        Placeholder.parsed("index", String.valueOf(customModelDataIndex)));
                break;
            case "flags":
                ArrayList<Boolean> flagList = new ArrayList<>(meta.getCustomModelDataComponent().getFlags());
                if(customModelDataIndex > flagList.size()){
                    getPlugin().getMessages().send(commandSender, "cmd-remove-invalid-value-provided-custom-model");
                    return true;
                }
                if(deletePosition){
                    flagList.remove(customModelDataIndex - 1);
                } else {
                    flagList.set(customModelDataIndex - 1, false);
                }
                customModelDataComponent.setFlags(flagList);
                meta.setCustomModelDataComponent(customModelDataComponent);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-remove-successfully-removed-flag-custom-model",
                        Placeholder.parsed("index", String.valueOf(customModelDataIndex)));
                break;
            case "colors":
                ArrayList<org.bukkit.Color> colorList = new ArrayList<>(meta.getCustomModelDataComponent().getColors());
                if(customModelDataIndex > colorList.size()){
                    getPlugin().getMessages().send(commandSender, "cmd-remove-invalid-value-provided-custom-model");
                    return true;
                }
                if(deletePosition){
                    colorList.remove(customModelDataIndex - 1);
                } else {
                    colorList.set(customModelDataIndex - 1, org.bukkit.Color.fromRGB(0, 0, 0));
                }
                customModelDataComponent.setColors(colorList);
                meta.setCustomModelDataComponent(customModelDataComponent);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-remove-successfully-removed-color-custom-model",
                        Placeholder.parsed("index", String.valueOf(customModelDataIndex)));
                break;
            default:
                getPlugin().getMessages().send(commandSender, "common-invalid-custom-model-data-type");
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        if(strings.length == 1)
            return List.of("strings", "floats", "flags", "colors");
        else
            return List.of();
    }
}
