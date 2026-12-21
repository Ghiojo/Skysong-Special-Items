package org.skysongdev.skysongitems.commands.traits;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
import org.skysongdev.skysongitems.utils.Trait;

import java.util.ArrayList;
import java.util.List;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class AddTrait implements TabExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(commandSender instanceof Player)) {
            getPlugin().getMessages().send(commandSender, "common-players-only-plain");
            return true;
        }
        Player player = (Player) commandSender;



        if(args.length < 1){
            getPlugin().getMessages().send(player, "add-trait-usage");
            return true;
        }
        TimingArgs timing = TimingArgs.readOrRefuse(player, args, 1, false);
        if (timing == null) {
            return true;
        }

        getPlugin().getUpdater().UpdateItem(player);
        ItemStack itemInMainHand = player.getInventory().getItemInMainHand();
        if (itemInMainHand.getType().isAir()) {
            getPlugin().getMessages().send(player, "common-must-hold-item-main-hand");
            return true;
        }

        if(!getPlugin().getTraitRegistry().contains(args[0])){
            getPlugin().getMessages().send(player, "common-invalid-trait");
            getPlugin().getMessages().send(player, "add-trait-valid-traits",
                    Placeholder.parsed("traits", String.valueOf(getPlugin().getTraitRegistry().getAll().stream().map(Trait::getId).toList())));
            return true;
        }

        if (timing.isLater()) {
            LaterEdits.schedule(player, itemInMainHand, timing, BuiltInTimerActions.ADD_TRAIT, args[0], null);
            return true;
        }
        boolean added = !ItemEditor.Result.ALREADY_PRESENT.equals(getPlugin().getItemEditor().forCommand(player).addTrait(itemInMainHand, args[0]));
        boolean timerChanged = ItemTimerScheduler.replaceOrCancel(itemInMainHand, timing.forTiming(),
                BuiltInTimerActions.REMOVE_TRAIT.id(), args[0]);
        player.updateInventory();
        getPlugin().getMessages().send(player, confirmation(added, timerChanged, timing),
                Placeholder.parsed("for_time", timing.forText()));
        return true;
    }

    /** The key of the message telling the player what changed. */
    private static String confirmation(boolean added, boolean timerChanged, TimingArgs timing) {
        if (added) {
            return "add-trait-added";
        }
        if (!timerChanged) {
            return "add-trait-already-has";
        }
        return timing.isTimed() ? "add-trait-now-lasts" : "add-trait-now-permanent";
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 2) {
            return TimingArgs.suggestions(args, 1);
        }
        if (args.length > 2) {
            return List.of();
        }
        ArrayList<String> traits = new ArrayList<>();
        for(Trait trait : getPlugin().getTraitRegistry().getAll()){
            traits.add(trait.getId());
        }
        return traits.stream().filter(a -> a.startsWith(args[0])).toList();
    }
}
