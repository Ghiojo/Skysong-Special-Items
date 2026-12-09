package org.skysongdev.skysongitems.commands.charges;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.skysongdev.skysongitems.commands.HeldStack;

/**
 * {@code /si charges reduce <amount> [time] [stack]}: takes charges off the held item. On a
 * stack, only one item loses them, as when an item is used, unless the command ends with
 * {@code stack}, which takes them off every item in it.
 */
public class ReduceCharges implements CommandExecutor {
    private final ChargesCommand parent;

    public ReduceCharges(ChargesCommand parent) {
        this.parent = parent;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        String[] negated = HeldStack.withoutWholeStack(strings).clone();
        if (negated.length > 0) {
            negated[0] = "-" + negated[0];
        }
        parent.addCharges.run(commandSender, negated, !HeldStack.asksForWholeStack(strings));
        return true;
    }
}
