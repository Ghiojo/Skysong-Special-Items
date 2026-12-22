package org.skysongdev.skysongitems.commands.custommodeldata;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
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

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class AddCustomModelData implements TabExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        if(strings.length != 2){
            getPlugin().getMessages().send(commandSender, "cmd-add-usage");
            return true;
        }
        Player player = (Player) commandSender;

        if(player.getInventory().getItemInMainHand().getType() == org.bukkit.Material.AIR){
            getPlugin().getMessages().send(commandSender, "common-must-holding-item-use-command");
            return true;
        }
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        ItemMeta meta = itemInHand.getItemMeta();
        CustomModelDataComponent cmd = meta.getCustomModelDataComponent();
        switch(strings[0].toLowerCase()){
            case "string":
                ArrayList<String> newStrings = new ArrayList<>(meta.getCustomModelDataComponent().getStrings());
                newStrings.add(strings[1]);
                cmd.setStrings(newStrings);
                meta.setCustomModelDataComponent(cmd);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-add-custom-model-data-with-id",
                        Placeholder.parsed("value", strings[1]));
                break;
            case "float":
                ArrayList<Float> newFloats = new ArrayList<>(meta.getCustomModelDataComponent().getFloats());
                try {
                    newFloats.add(Float.parseFloat(strings[1]));
                } catch (NumberFormatException e) {
                    getPlugin().getMessages().send(commandSender, "cmd-add-invalid-float-value-provided-please");
                    return true;
                }
                cmd.setFloats(newFloats);
                meta.setCustomModelDataComponent(cmd);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-add-custom-model-data-with-id",
                        Placeholder.parsed("value", strings[1]));
                break;
            case "flag":
                ArrayList<Boolean> newFlags = new ArrayList<>(meta.getCustomModelDataComponent().getFlags());
                if(strings[1].equalsIgnoreCase("true") || strings[1].equalsIgnoreCase("false")){
                    newFlags.add(Boolean.parseBoolean(strings[1]));
                } else {
                    getPlugin().getMessages().send(commandSender, "cmd-add-invalid-flag-value-provided-please");
                    return true;
                }
                cmd.setFlags(newFlags);
                meta.setCustomModelDataComponent(cmd);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-add-custom-model-data-with-id",
                        Placeholder.parsed("value", strings[1]));
                break;
            case "color":
                ArrayList<Color> newColors = new ArrayList<>(meta.getCustomModelDataComponent().getColors());
                try {
                    String[] rgb = strings[1].split(",");
                    if (rgb.length != 3) {
                        getPlugin().getMessages().send(commandSender, "cmd-add-invalid-color-format-please-enter");
                        return true;
                    }
                    int r = Integer.parseInt(rgb[0].trim());
                    int g = Integer.parseInt(rgb[1].trim());
                    int b = Integer.parseInt(rgb[2].trim());
                    if (!isColorComponent(r) || !isColorComponent(g) || !isColorComponent(b)) {
                        getPlugin().getMessages().send(commandSender, "common-invalid-color-value-provided-r");
                        return true;
                    }
                    newColors.add(Color.fromRGB(r, g, b));
                } catch (NumberFormatException e) {
                    getPlugin().getMessages().send(commandSender, "cmd-add-invalid-color-value-provided-please");
                    return true;
                }
                cmd.setColors(newColors);
                meta.setCustomModelDataComponent(cmd);
                itemInHand.setItemMeta(meta);
                getPlugin().getMessages().send(commandSender, "cmd-add-custom-model-data-with-id",
                        Placeholder.parsed("value", strings[1]));
                break;
            default:
                getPlugin().getMessages().send(commandSender, "cmd-add-invalid-custom-model-data-type");
        }

        return true;
    }

    /** Whether {@code value} fits in one channel of an RGB colour, which {@link Color#fromRGB} requires. */
    static boolean isColorComponent(int value) {
        return value >= 0 && value <= 255;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] strings) {
        if(strings.length == 1){
            return List.of("string", "float", "flag", "color");
        }
        return List.of();
    }
}
