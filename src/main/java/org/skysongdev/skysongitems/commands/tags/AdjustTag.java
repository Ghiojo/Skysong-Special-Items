package org.skysongdev.skysongitems.commands.tags;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.api.TagType;
import org.skysongdev.skysongitems.commands.timer.LaterEdits;
import org.skysongdev.skysongitems.commands.timer.TimingArgs;
import org.skysongdev.skysongitems.timer.ItemTimerScheduler;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.TagRegistry;
import org.skysongdev.skysongitems.utils.TagTypes;

import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si tag add <tag> <amount>} and {@code /si tag reduce <tag> <amount>}: counts a
 * number tag on the held item up or down. A tag the item doesn't have counts as 0, and the
 * tag never goes below 0. With a time on its own, such as {@code 24h}, the same amount is
 * taken back off (or given back) once the time has passed.
 */
public class AdjustTag implements TabExecutor {
    private final boolean reduce;

    /** @param reduce whether this is {@code reduce}, which takes the amount off */
    public AdjustTag(boolean reduce) {
        this.reduce = reduce;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        Player player = (Player) sender;
        if (args.length < 2) {
            getPlugin().getMessages().send(player, "adjust-tag-usage",
                    Placeholder.parsed("name", String.valueOf(name())));
            return true;
        }
        TimingArgs timing = TimingArgs.readOrRefuse(player, args, 2, false);
        if (timing == null) {
            return true;
        }
        getPlugin().getUpdater().UpdateItem(player);
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            getPlugin().getMessages().send(player, "common-must-hold-item-main-hand");
            return true;
        }
        String amount = reduce ? ItemTimerScheduler.negated(args[1]) : args[1];
        ItemEditor.Result result = timing.isLater()
                ? LaterEdits.schedule(player, item, timing, BuiltInTimerActions.ADD_TAG, args[0], amount)
                : getPlugin().getItemEditor().forCommand(player).addTag(item, args[0], amount);
        if (!ItemEditor.Result.DONE.equals(result)) {
            getPlugin().getMessages().send(player, failureMessage(result));
            return true;
        }
        if (!timing.isLater()) {
            confirm(player, item, args[0], amount, timing);
        }
        return true;
    }

    /** Tells the player the tag's new value and, for a time on its own, stores the undo. */
    private static void confirm(Player player, ItemStack item, String tagId, String amount, TimingArgs timing) {
        getPlugin().syncPermissionItems(player);
        getPlugin().getMessages().send(player, "adjust-tag-tag-now", Placeholder.parsed("tag", String.valueOf(tagId)),
                Placeholder.parsed("value", String.valueOf(currentValue(item, tagId))));
        if (timing.isTimed()) {
            LaterEdits.undoLater(player, item, timing, BuiltInTimerActions.ADD_TAG, tagId, ItemTimerScheduler.negated(amount));
        }
    }

    private String name() {
        return reduce ? "reduce" : "add";
    }

    /** The key of the message telling the player why the tag couldn't be changed. */
    private static String failureMessage(ItemEditor.Result result) {
        return switch (result) {
            case NOT_NUMERIC -> "adjust-tag-not-numeric";
            case NOT_A_NUMBER -> "adjust-tag-not-a-number";
            default -> "adjust-tag-invalid-tag";
        };
    }

    private static String currentValue(ItemStack item, String tagId) {
        TagRegistry.RegisteredTag tag = getPlugin().getTagRegistry().find(tagId);
        Object value = item.getPersistentDataContainer().get(tag.key(), tag.type());
        return String.valueOf(value);
    }

    /** Offers the registered number tags. */
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length > 2) {
            return TimingArgs.suggestions(args, 2);
        }
        if (args.length != 1) {
            return List.of();
        }
        TagRegistry tags = getPlugin().getTagRegistry();
        return tags.getKeys().stream()
                .filter(key -> isNumber(TagTypes.of(tags.getType(key))))
                .map(key -> key.getKey())
                .filter(id -> id.startsWith(args[0]))
                .toList();
    }

    private static boolean isNumber(TagType type) {
        return TagType.INT.equals(type) || TagType.FLOAT.equals(type);
    }
}
