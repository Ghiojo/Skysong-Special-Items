package org.skysongdev.skysongitems.commands.charges;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.commands.HeldStack;
import org.skysongdev.skysongitems.commands.timer.LaterEdits;
import org.skysongdev.skysongitems.commands.timer.TimingArgs;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemEditor;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class AddCharges implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        run(commandSender, strings, false);
        return true;
    }

    /**
     * Adds the typed amount of charges to the held item, or takes them off for a negative amount.
     *
     * @param oneItem whether only one item of a held stack changes, as when it is used, instead of all of them
     */
    void run(CommandSender commandSender, String[] strings, boolean oneItem) {
        if(strings.length < 1){
            commandSender.sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + "<red>Please type in lore for the item!"));
            return;
        }
        Player player = (Player) commandSender;
        TimingArgs timing = timingFor(player, strings);
        if (timing == null) {
            return;
        }
        getPlugin().getUpdater().UpdateItem(player);
        ItemStack item = player.getInventory().getItemInMainHand();
        if(item == null || item.getType() == Material.AIR){
            commandSender.sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + "<red>Please hold the item you wish to lore!"));
            return;
        }
        Integer num = parse(strings[0]);
        if(num == null){
            commandSender.sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + "<red>Please type in a valid number!"));
            return;
        }
        ItemEditor.Result result = oneItem
                ? HeldStack.editOne(player, item, one -> change(player, one, num, timing))
                : change(player, item, num, timing);
        report(player, result);
    }

    /** Adds the charges to the item, now or on a timer, and stores taking them back off for a timed change. */
    private static ItemEditor.Result change(Player player, ItemStack item, int num, TimingArgs timing) {
        boolean ignoreLock = player.hasPermission("skysongspecialitems.cit");
        ItemEditor.Result result = timing.isLater()
                ? LaterEdits.schedule(player, item, timing, BuiltInTimerActions.ADD_CHARGES, null, String.valueOf(num))
                : getPlugin().getItemEditor().forCommand(player).addCharges(item, num, ignoreLock);
        if (timing.isTimed()) {
            undoLater(player, item, timing, num, result);
        }
        return result;
    }

    private static @Nullable Integer parse(String amount) {
        try {
            return Integer.parseInt(amount);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** The time typed after the amount, or null when the player was told it can't be used. */
    private static @Nullable TimingArgs timingFor(Player player, String[] args) {
        if (TimingArgs.refusedForPlayer(player, args, 1)) {
            return null;
        }
        return TimingArgs.readOrRefuse(player, args, 1, false);
    }

    /** After adding the charges for a while, stores taking them back off. */
    private static void undoLater(Player player, ItemStack item, TimingArgs timing, int added, ItemEditor.Result result) {
        if (ItemEditor.Result.DONE.equals(result)) {
            LaterEdits.undoLater(player, item, timing, BuiltInTimerActions.ADD_CHARGES, null, String.valueOf(-added));
        }
    }

    private static void report(Player player, ItemEditor.Result result) {
        if(ItemEditor.Result.NOT_CHARGED.equals(result)){
            player.sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + "<red>This item doesn't use charges!"));
        } else if(ItemEditor.Result.ADDING_LOCKED.equals(result)){
            player.sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + "<red>You cannot add charges to this item!"));
        } else {
            player.updateInventory();
        }
    }
}
