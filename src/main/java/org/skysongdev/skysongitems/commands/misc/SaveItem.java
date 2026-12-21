package org.skysongdev.skysongitems.commands.misc;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;
import org.skysongdev.skysongitems.utils.SkysongItem;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si saveitem [folder] [name] [-o]}: saves the held item as a template in
 * GeneratedItems, or in a subfolder of it such as {@code weapons} or {@code weapons/swords}.
 * The file is named after the item unless a name is given, and {@code /} as the folder saves
 * at the top level with a name. An existing template is only replaced with {@code -o}.
 */
public class SaveItem implements TabExecutor {
    /** The flag that lets a save replace a template with the same id. */
    static final String REPLACE_FLAG = "-o";
    /** The folder argument that stands for GeneratedItems itself, so a name can follow it. */
    static final String TOP_LEVEL = "/";

    /** Where the held item is saved, read from the command's arguments. */
    private record Target(String folder, String name, boolean replace) {}

    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        if(!commandSender.hasPermission("skysongitems.save")) {
            getPlugin().getMessages().send(commandSender, "common-no-permission");
            return false;
        }
        if(!(commandSender instanceof Player player))
            return false;
        Target target = parse(player, strings);
        if(target == null)
            return true;
        if(player.getInventory().getItemInMainHand().getType().isAir()) {
            getPlugin().getMessages().send(player, "save-item-please-hold-item-main-hand");
            return false;
        }
        updateIfOutdated(player);
        save(player, target);
        return true;
    }

    /** Reads the folder, name and replace flag, telling the player and returning null when they are not valid. */
    private static Target parse(Player player, String[] strings) {
        boolean replace = Arrays.asList(strings).contains(REPLACE_FLAG);
        String[] args = Arrays.stream(strings).filter(arg -> !REPLACE_FLAG.equals(arg)).toArray(String[]::new);
        if(args.length > 2) {
            getPlugin().getMessages().send(player, "save-item-usage");
            return null;
        }
        String folder = args.length == 0 || TOP_LEVEL.equals(args[0]) ? "" : args[0];
        if(!ItemTemplateRepository.isValidFolder(folder)) {
            getPlugin().getMessages().send(player, "save-item-folder-names-may-only-use");
            return null;
        }
        String name = args.length == 2 ? args[1] : null;
        if(name != null && !ItemTemplateRepository.isValidName(name)) {
            getPlugin().getMessages().send(player, "save-item-file-names-may-only-use");
            return null;
        }
        return new Target(folder, name, replace);
    }

    private static void save(Player player, Target target) {
        SkysongItem item = ItemTemplateRepository.templateOf(player.getInventory().getItemInMainHand());
        String id = ItemTemplateRepository.savedItemId(item, target.folder(), target.name());
        boolean exists = ItemTemplateRepository.savedItemFile(id).isFile();
        if(exists && !target.replace()) {
            getPlugin().getMessages().send(player, "save-item-item-already-saved-as-add",
                    Placeholder.parsed("id", String.valueOf(id)));
            return;
        }
        ItemTemplateRepository.save(item, target.folder(), target.name());
        getPlugin().getMessages().send(player, exists ? "save-item-replaced" : "save-item-saved",
                Placeholder.parsed("id", id));
        warnIfFurnitureNotLoaded(player, item.getFurnitureId());
        SkysongItems.getPlugin().fixFilePaths();
        // A transformation may point to the item just saved, as its new or updated form.
        SkysongItems.getPlugin().reloadTransformations();
    }

    /** Warns, as /si furniture set does, that the saved furniture id names nothing CraftEngine has loaded. */
    private static void warnIfFurnitureNotLoaded(Player player, @Nullable String furnitureId) {
        if (furnitureId != null && SkysongItems.getPlugin().getCraftEngine()
                .filter(craftEngine -> !craftEngine.isLoaded(furnitureId)).isPresent()) {
            getPlugin().getMessages().send(player, "save-item-craftengine-has-no-item-loaded",
                    Placeholder.parsed("furniture_id", String.valueOf(furnitureId)));
        }
    }

    /**
     * Suggests {@code /} and the existing subfolders of GeneratedItems for the folder, the
     * held item's own file name for the name, and then the replace flag.
     */
    @Override
    public List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        Stream<String> suggestions = switch (strings.length) {
            case 1 -> Stream.concat(Stream.of(TOP_LEVEL), ItemTemplateRepository.savedItemFolders().stream());
            case 2 -> defaultName(commandSender);
            case 3 -> Stream.of(REPLACE_FLAG);
            default -> Stream.empty();
        };
        String typed = strings.length == 0 ? "" : strings[strings.length - 1];
        return suggestions.filter(suggestion -> suggestion.startsWith(typed)).toList();
    }

    /** The name the held item is saved under when no name is given. */
    private static Stream<String> defaultName(CommandSender sender) {
        if(!(sender instanceof Player player) || player.getInventory().getItemInMainHand().getType().isAir())
            return Stream.empty();
        return Stream.of(ItemTemplateRepository.templateOf(player.getInventory().getItemInMainHand()).getFormattedName());
    }

    private static void updateIfOutdated(Player player) {
        String version = player.getInventory().getItemInMainHand().getPersistentDataContainer()
                .get(ItemKeys.VERSION, PersistentDataType.STRING);
        if(!Objects.equals(version, Constants.ITEM_VERSION)) {
            SkysongItems.getPlugin().getUpdater().UpdateItem(player);
        }
    }

}
