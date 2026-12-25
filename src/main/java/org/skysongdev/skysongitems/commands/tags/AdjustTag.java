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
import org.skysongdev.skysongitems.timer.TimerAction;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.TagRegistry;
import org.skysongdev.skysongitems.utils.TagText;
import org.skysongdev.skysongitems.utils.TagTypes;

import java.util.List;
import java.util.Optional;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si tag add <tag> <amount>} and {@code /si tag reduce <tag> <amount>}: counts a
 * number tag on the held item up or down. A tag the item doesn't have counts as 0, and the
 * tag never goes below 0. With a time on its own, such as {@code 24h}, the same amount is
 * taken back off (or given back) once the time has passed.
 *
 * <p>On an array tag, {@code add} puts a value at the end and {@code reduce} takes off its
 * last occurrence, or with {@code #2} the array's second value; with a time on its own, the
 * value is taken back off (or put back at the end) once the time has passed.
 */
public class AdjustTag implements TabExecutor {
    private final boolean reduce;

    /** @param reduce whether this is {@code reduce}, which takes the amount off */
    public AdjustTag(boolean reduce) {
        this.reduce = reduce;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] typed) {
        Player player = (Player) sender;
        Optional<String[]> arguments = arguments(player, typed);
        if (arguments.isEmpty()) {
            return true;
        }
        String[] args = arguments.get();
        TimingArgs timing = TimingArgs.readOrRefuse(player, args, 2, false);
        if (timing == null) {
            return true;
        }
        Optional<ItemStack> item = heldItem(player);
        if (item.isEmpty()) {
            return true;
        }
        if (isArray(args[0])) {
            editArray(player, item.get(), args, timing);
        } else {
            editNumber(player, item.get(), args, timing);
        }
        return true;
    }

    /** The item in the player's main hand, brought up to date, or empty after telling them they hold none. */
    private static Optional<ItemStack> heldItem(Player player) {
        getPlugin().getUpdater().UpdateItem(player);
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            getPlugin().getMessages().send(player, "common-must-hold-item-main-hand");
            return Optional.empty();
        }
        return Optional.of(item);
    }

    /** Adds the amount to the number tag or takes it off, now or later, and confirms it. */
    private void editNumber(Player player, ItemStack item, String[] args, TimingArgs timing) {
        String amount = reduce ? ItemTimerScheduler.negated(args[1]) : args[1];
        ItemEditor.Result result = timing.isLater()
                ? LaterEdits.schedule(player, item, timing, BuiltInTimerActions.ADD_TAG, args[0], amount)
                : getPlugin().getItemEditor().forCommand(player).addTag(item, args[0], amount);
        if (!ItemEditor.Result.DONE.equals(result)) {
            getPlugin().getMessages().send(player, failureMessage(result));
        } else if (!timing.isLater()) {
            confirm(player, item, args[0], amount, timing);
        }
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

    /**
     * The arguments split where a space falls outside quotes, or empty after telling the player
     * a quote is left open or the tag or amount is missing.
     */
    private Optional<String[]> arguments(Player player, String[] typed) {
        Optional<String[]> tokens = TagText.tokens(typed);
        if (tokens.isEmpty()) {
            getPlugin().getMessages().send(player, "set-tag-open-quote");
        } else if (tokens.get().length < 2) {
            getPlugin().getMessages().send(player, "adjust-tag-usage", Placeholder.parsed("name", String.valueOf(name())));
            return Optional.empty();
        }
        return tokens;
    }

    /** Adds the value to the array or takes it off, now or later, and confirms it. */
    private void editArray(Player player, ItemStack item, String[] args, TimingArgs timing) {
        TimerAction action = reduce ? BuiltInTimerActions.REMOVE_ELEMENT : BuiltInTimerActions.ADD_ELEMENT;
        String undoValue = reduce ? removedValue(item, args[0], args[1]) : args[1];
        ItemEditor editor = getPlugin().getItemEditor().forCommand(player);
        ItemEditor.Result result;
        if (timing.isLater()) {
            result = LaterEdits.schedule(player, item, timing, action, args[0], args[1]);
        } else {
            result = reduce ? editor.removeElement(item, args[0], args[1]) : editor.addElement(item, args[0], args[1]);
        }
        if (!ItemEditor.Result.DONE.equals(result)) {
            getPlugin().getMessages().send(player, failureMessage(result));
        } else if (!timing.isLater()) {
            getPlugin().syncPermissionItems(player);
            getPlugin().getMessages().send(player, "adjust-tag-tag-now", Placeholder.parsed("tag", String.valueOf(args[0])),
                    Placeholder.parsed("value", String.valueOf(currentValue(item, args[0]))));
            undoArrayEditLater(player, item, timing, args[0], undoValue);
        }
    }

    /** For a time on its own, stores the edit that puts the array back once it has passed. */
    private void undoArrayEditLater(Player player, ItemStack item, TimingArgs timing, String tagId, String value) {
        if (timing.isTimed() && value != null) {
            TimerAction undo = reduce ? BuiltInTimerActions.ADD_ELEMENT : BuiltInTimerActions.REMOVE_ELEMENT;
            LaterEdits.undoLater(player, item, timing, undo, tagId, value);
        }
    }

    /** The value a reduce of this text would take off the array, in text form, or null when it has none. */
    private static String removedValue(ItemStack item, String tagId, String text) {
        return ItemEditor.removedElement(item, getPlugin().getTagRegistry().find(tagId), text).orElse(null);
    }

    private static boolean isArray(String tagId) {
        TagRegistry.RegisteredTag tag = getPlugin().getTagRegistry().find(tagId);
        return tag != null && TagTypes.isArray(tag.type());
    }

    private String name() {
        return reduce ? "reduce" : "add";
    }

    /** The key of the message telling the player why the tag couldn't be changed. */
    private static String failureMessage(ItemEditor.Result result) {
        return switch (result) {
            case NOT_NUMERIC -> "adjust-tag-not-numeric";
            case NOT_A_NUMBER -> "adjust-tag-not-a-number";
            case NOT_A_BOOLEAN -> "set-tag-not-a-boolean";
            case MISSING -> "adjust-tag-value-missing";
            case ALREADY_PRESENT -> "adjust-tag-already-has";
            case TOO_MANY_VALUES -> "set-tag-too-many-values";
            default -> "adjust-tag-invalid-tag";
        };
    }

    private static String currentValue(ItemStack item, String tagId) {
        TagRegistry.RegisteredTag tag = getPlugin().getTagRegistry().find(tagId);
        return TagText.display(item.getPersistentDataContainer().get(tag.key(), tag.type()));
    }

    /** Offers the registered number and array tags, and for {@code reduce} the held array's values. */
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length > 2) {
            return TimingArgs.suggestions(args, 2);
        }
        if (args.length == 2) {
            return reduce && sender instanceof Player player ? heldValues(player, args[0]) : List.of();
        }
        TagRegistry tags = getPlugin().getTagRegistry();
        return tags.getKeys().stream()
                .filter(key -> isNumber(TagTypes.of(tags.getType(key))) || TagTypes.isArray(tags.getType(key)))
                .map(key -> key.getKey())
                .filter(id -> id.startsWith(args[0]))
                .toList();
    }

    /** The values of the held item's array, each as it would be typed. */
    private static List<String> heldValues(Player player, String tagId) {
        TagRegistry.RegisteredTag tag = getPlugin().getTagRegistry().find(tagId);
        if (tag == null || !TagTypes.isArray(tag.type())) {
            return List.of();
        }
        Object values = player.getInventory().getItemInMainHand().getPersistentDataContainer().get(tag.key(), tag.type());
        if (!(values instanceof List<?> list)) {
            return List.of();
        }
        return list.stream().map(value -> TagText.ofArray(List.of(value))).distinct().toList();
    }

    private static boolean isNumber(TagType type) {
        return TagType.INT.equals(type) || TagType.FLOAT.equals(type);
    }
}
