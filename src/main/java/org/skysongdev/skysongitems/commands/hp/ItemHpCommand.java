package org.skysongdev.skysongitems.commands.hp;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.commands.HeldStack;
import org.skysongdev.skysongitems.commands.timer.LaterEdits;
import org.skysongdev.skysongitems.commands.timer.TimingArgs;
import org.skysongdev.skysongitems.timer.TimerAction;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.ItemEditor;

import java.util.List;
import java.util.Locale;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si hp}: changes the HP of the held item. HP works like charges, except
 * that players cannot restore it: everyone may {@code reduce} it, and only staff
 * may {@code set}, {@code setmax}, {@code add} or {@code remove} it. Staff may also
 * make any of these changes later with {@code after <time>}, or again and again with
 * {@code every <time>}, and add or reduce HP for a while with a time on its own, such as
 * {@code add 5 24h}: the same amount is taken back off once the time has passed.
 * Reducing a stack takes the HP off one of its items, unless {@code stack} ends the command.
 */
public class ItemHpCommand implements TabExecutor {
    /** The permission staff need to restore, set or remove an item's HP. */
    public static final String STAFF_PERMISSION = "skysongspecialitems.cit";

    private static final String REDUCE = "reduce";
    private static final String REMOVE = "remove";
    private static final List<String> STAFF_SUBCOMMANDS = List.of("set", "setmax", "add", REDUCE, REMOVE);
    private static final String USAGE = "/si hp (" + String.join("|", STAFF_SUBCOMMANDS)
            + ") (amount) [time | after <time> | every <time>] [stack]";
    private static final List<String> PLAYER_SUBCOMMANDS = List.of(REDUCE);

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        String subcommand = allowedSubcommand(sender, args);
        if (subcommand == null) {
            return true;
        }
        Player player = (Player) sender;
        boolean oneItem = reducesOneItem(subcommand, args);
        String[] typed = oneItem ? args : HeldStack.withoutWholeStack(args);
        int ownCount = REMOVE.equals(subcommand) ? 1 : 2;
        if (TimingArgs.refusedForPlayer(player, typed, ownCount)) {
            return true;
        }
        TimingArgs timing = TimingArgs.readOrRefuse(player, typed, ownCount, !undoable(subcommand));
        if (timing == null) {
            return true;
        }
        getPlugin().getUpdater().UpdateItem(player);
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            getPlugin().getMessages().send(sender, "item-hp-please-hold-item-wish-edit");
            return true;
        }
        run(player, item, new Edit(subcommand, typed, timing), oneItem);
        player.updateInventory();
        return true;
    }

    /**
     * Runs the subcommand on the held item. Reducing changes one item of a stack, like using
     * it does, unless the player typed {@value HeldStack#WHOLE_STACK} at the end.
     */
    private static void run(Player player, ItemStack item, Edit edit, boolean oneItem) {
        if (REMOVE.equals(edit.subcommand())) {
            remove(player, item, edit.timing());
        } else if (oneItem) {
            HeldStack.editOne(player, item, one -> editAmount(player, one, edit));
        } else {
            editAmount(player, item, edit);
        }
    }

    /** Whether this is a reduce that changes one item of the stack: one without {@code stack} at the end. */
    private static boolean reducesOneItem(String subcommand, String[] args) {
        return REDUCE.equals(subcommand) && !HeldStack.asksForWholeStack(args);
    }

    /** The subcommand typed, or null when the sender was told it can't be run. */
    private static @Nullable String allowedSubcommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            getPlugin().getMessages().send(sender, "item-hp-usage", Placeholder.parsed("usage", String.valueOf(USAGE)));
            return null;
        }
        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if (!subcommandsFor(sender).contains(subcommand)) {
            getPlugin().getMessages().send(sender, STAFF_SUBCOMMANDS.contains(subcommand)
                    ? "common-no-permission-for-command" : "item-hp-unknown-subcommand",
                    Placeholder.parsed("usage", USAGE));
            return null;
        }
        return subcommand;
    }

    /** A subcommand that takes an amount, as typed. */
    private record Edit(String subcommand, String[] args, TimingArgs timing) {
    }

    private static void remove(Player player, ItemStack item, TimingArgs timing) {
        if (timing.isLater()) {
            LaterEdits.schedule(player, item, timing, BuiltInTimerActions.REMOVE_HP, null, null);
        } else {
            getPlugin().getItemEditor().forCommand(player).removeItemHp(item);
        }
    }

    /** Runs a subcommand that takes an amount, now or on a timer, telling the player why when it fails. */
    private static ItemEditor.Result editAmount(Player player, ItemStack item, Edit edit) {
        Integer amount = edit.args().length < 2 ? null : parse(edit.args()[1]);
        if (amount == null) {
            getPlugin().getMessages().send(player, "common-please-type-valid-number");
            return ItemEditor.Result.INVALID_AMOUNT;
        }
        ItemEditor.Result result = edit.timing().isLater()
                ? schedule(player, item, edit, amount)
                : apply(getPlugin().getItemEditor().forCommand(player), item, edit.subcommand(), amount);
        reportFailure(player, result, edit.args()[1]);
        if (ItemEditor.Result.DONE.equals(result) && edit.timing().isTimed()) {
            int added = REDUCE.equals(edit.subcommand()) ? -amount : amount;
            LaterEdits.undoLater(player, item, edit.timing(), BuiltInTimerActions.ADD_HP, null, String.valueOf(-added));
        }
        return result;
    }

    /** Tells the player why an edit failed; says nothing when it worked. */
    private static void reportFailure(Player player, ItemEditor.Result result, String typedAmount) {
        if (ItemEditor.Result.NO_HP.equals(result)) {
            getPlugin().getMessages().send(player, "item-hp-item-doesnt-have-hp");
        } else if (ItemEditor.Result.INVALID_AMOUNT.equals(result)) {
            getPlugin().getMessages().send(player, "item-hp-out-range",
                    Placeholder.parsed("typed_amount", String.valueOf(typedAmount)));
        }
    }

    /**
     * Whether the subcommand's change can be undone after a time on its own, such as
     * {@code add 5 24h}: adding and reducing can, by the same amount; setting and removing
     * can't, since the old value isn't kept.
     */
    private static boolean undoable(String subcommand) {
        return "add".equals(subcommand) || REDUCE.equals(subcommand);
    }

    private static ItemEditor.Result apply(ItemEditor editor, ItemStack item, String subcommand, int amount) {
        return switch (subcommand) {
            case "set" -> editor.setItemHp(item, amount);
            case "setmax" -> editor.setMaxItemHp(item, amount);
            case "add" -> editor.addItemHp(item, amount);
            default -> reduce(editor, item, amount);
        };
    }

    /** Stores the change as a timer; reducing is stored as adding a negative amount. */
    private static ItemEditor.Result schedule(Player player, ItemStack item, Edit edit, int amount) {
        if (REDUCE.equals(edit.subcommand()) && amount < 0) {
            return ItemEditor.Result.INVALID_AMOUNT;
        }
        TimerAction action = switch (edit.subcommand()) {
            case "set" -> BuiltInTimerActions.SET_HP;
            case "setmax" -> BuiltInTimerActions.SET_MAX_HP;
            default -> BuiltInTimerActions.ADD_HP;
        };
        int value = REDUCE.equals(edit.subcommand()) ? -amount : amount;
        return LaterEdits.schedule(player, item, edit.timing(), action, null, String.valueOf(value));
    }

    /** Takes HP off the item; a negative amount would restore it, so it is refused. */
    private static ItemEditor.Result reduce(ItemEditor editor, ItemStack item, int amount) {
        if (amount < 0) {
            return ItemEditor.Result.INVALID_AMOUNT;
        }
        return editor.addItemHp(item, -amount);
    }

    private static Integer parse(String amount) {
        try {
            return Integer.parseInt(amount);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<String> subcommandsFor(CommandSender sender) {
        return sender.hasPermission(STAFF_PERMISSION) ? STAFF_SUBCOMMANDS : PLAYER_SUBCOMMANDS;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                                      @NotNull String[] args) {
        if (args.length > 1) {
            List<String> times = timeSuggestions(sender, args);
            return REDUCE.equalsIgnoreCase(args[0]) ? HeldStack.withWholeStack(times, args) : times;
        }
        return subcommandsFor(sender).stream().filter(name -> name.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
    }

    /** Example times after the amount, or right after {@code remove}, for staff. */
    private static List<String> timeSuggestions(CommandSender sender, String[] args) {
        int ownCount = REMOVE.equalsIgnoreCase(args[0]) ? 1 : 2;
        if (args.length <= ownCount || !sender.hasPermission(STAFF_PERMISSION)) {
            return List.of();
        }
        return TimingArgs.suggestions(args, ownCount);
    }
}
