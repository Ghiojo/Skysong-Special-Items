package org.skysongdev.skysongitems.commands.tags;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.commands.timer.LaterEdits;
import org.skysongdev.skysongitems.commands.timer.TimingArgs;
import org.skysongdev.skysongitems.timer.ItemTimerScheduler;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.TagRegistry;
import org.skysongdev.skysongitems.utils.TagText;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class SetTag implements TabExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] typed) {
        if (!(commandSender instanceof Player)) {
            getPlugin().getMessages().send(commandSender, "common-players-only-plain");
            return true;
        }
        Player player = (Player) commandSender;
        Optional<String[]> arguments = arguments(player, typed);
        if (arguments.isEmpty()) {
            return true;
        }
        String[] strings = arguments.get();
        TimingArgs timing = TimingArgs.readOrRefuse(player, strings, 2, false);
        if (timing == null) {
            return true;
        }

        getPlugin().getUpdater().UpdateItem(player);
        ItemStack itemInMainHand = player.getInventory().getItemInMainHand();
        if (itemInMainHand.getType().isAir()) {
            getPlugin().getMessages().send(player, "common-must-hold-item-main-hand");
            return true;
        }

        ItemEditor.Result result = timing.isLater()
                ? LaterEdits.schedule(player, itemInMainHand, timing, BuiltInTimerActions.SET_TAG, strings[0], strings[1])
                : getPlugin().getItemEditor().forCommand(player).setTag(itemInMainHand, strings[0], strings[1]);
        if(!ItemEditor.Result.DONE.equals(result)){
            getPlugin().getMessages().send(player, failureMessage(result));
            return true;
        }
        if (timing.isLater()) {
            return true;
        }
        ItemTimerScheduler.replaceOrCancel(itemInMainHand, timing.forTiming(), BuiltInTimerActions.REMOVE_TAG.id(), strings[0]);
        getPlugin().syncPermissionItems(player);

        getPlugin().getMessages().send(player, "set-tag-tag-set-successfully",
                Placeholder.parsed("tag", strings[0]),
                Placeholder.parsed("value", storedValue(itemInMainHand, strings[0])),
                Placeholder.parsed("for_time", String.valueOf(timing.forText())));

        return true;
    }


    /**
     * The arguments split where a space falls outside quotes, or empty after telling the player
     * a quote is left open or the tag or value is missing.
     */
    private static Optional<String[]> arguments(Player player, String[] typed) {
        Optional<String[]> tokens = TagText.tokens(typed);
        if (tokens.isEmpty()) {
            getPlugin().getMessages().send(player, "set-tag-open-quote");
        } else if (tokens.get().length < 2) {
            getPlugin().getMessages().send(player, "set-tag-usage");
            return Optional.empty();
        }
        return tokens;
    }

    /** The key of the message telling the player why the tag couldn't be set. */
    private static String failureMessage(ItemEditor.Result result) {
        return switch (result) {
            case NOT_A_NUMBER -> "set-tag-not-a-number";
            case NOT_A_BOOLEAN -> "set-tag-not-a-boolean";
            case TOO_MANY_VALUES -> "set-tag-too-many-values";
            default -> "remove-tag-invalid-tag";
        };
    }

    /** The tag's value on the item as players read it, an array's values with commas between them. */
    private static String storedValue(ItemStack item, String tagId) {
        TagRegistry.RegisteredTag tag = getPlugin().getTagRegistry().find(tagId);
        return TagText.display(item.getPersistentDataContainer().get(tag.key(), tag.type()));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        ArrayList<String> tags = new ArrayList<>();
        Player player = (Player) commandSender;
        if(player.getInventory().getItemInMainHand().getType().isAir())
            return List.of("NO ITEM IN HAND");

        if(strings.length == 1){
            for(NamespacedKey tag : getPlugin().getTagRegistry().getKeys()){
                    tags.add(tag.getKey());
            }
            return tags.stream().filter(a -> a.startsWith(strings[0])).toList();
        }

        if(strings.length == 3){
            return TimingArgs.suggestions(strings, 2);
        }
        if(strings.length >= 2){
            return List.of();
        }

        return tags;
    }
}
