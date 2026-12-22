package org.skysongdev.skysongitems.commands.charges;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.commands.timer.LaterEdits;
import org.skysongdev.skysongitems.commands.timer.TimingArgs;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.ItemEditor;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class SetMaxCharges implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        if(strings.length < 1){
            getPlugin().getMessages().send(commandSender, "common-please-type-lore-for-item");
            return true;
        }
        Player player = (Player) commandSender;
        TimingArgs timing = TimingArgs.readOrRefuse(player, strings, 1, true);
        if (timing == null) {
            return true;
        }
        getPlugin().getUpdater().UpdateItem(player);
        ItemStack item = player.getInventory().getItemInMainHand();
        int num;
        if(item == null || item.getType() == Material.AIR){
            getPlugin().getMessages().send(commandSender, "common-please-hold-item-wish-lore");
            return true;
        }
        try{
            num = Integer.parseInt(strings[0]);
        }catch (NumberFormatException e){
            getPlugin().getMessages().send(commandSender, "common-please-type-valid-number");
            return true;
        }
        ItemEditor.Result result = timing.isLater()
                ? LaterEdits.schedule(player, item, timing, BuiltInTimerActions.SET_MAX_CHARGES, null, String.valueOf(num))
                : getPlugin().getItemEditor().forCommand(player).setMaxCharges(item, num);
        if(ItemEditor.Result.INVALID_AMOUNT.equals(result)){
            getPlugin().getMessages().send(commandSender, "set-max-charges-negative-or-zero",
                    Placeholder.parsed("amount", strings[0]));
            return true;
        }
        player.updateInventory();
        return true;
    }
}
