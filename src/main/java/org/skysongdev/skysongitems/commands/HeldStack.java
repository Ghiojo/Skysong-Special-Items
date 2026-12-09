package org.skysongdev.skysongitems.commands;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.utils.ItemEditor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Lets a command change one item of the stack a player holds, as using an item does, instead
 * of every item in it. Commands that do this take {@value #WHOLE_STACK} as their last word to
 * change the whole stack instead.
 */
public final class HeldStack {
    /** The last word that makes a command change the whole held stack. */
    public static final String WHOLE_STACK = "stack";

    private HeldStack() {
    }

    /** Whether the arguments end with {@value #WHOLE_STACK}. */
    public static boolean asksForWholeStack(String[] args) {
        return args.length > 0 && WHOLE_STACK.equals(args[args.length - 1].toLowerCase(Locale.ROOT));
    }

    /** The arguments without a final {@value #WHOLE_STACK}. */
    public static String[] withoutWholeStack(String[] args) {
        return asksForWholeStack(args) ? Arrays.copyOf(args, args.length - 1) : args;
    }

    /**
     * Tab completions with {@value #WHOLE_STACK} added once the amount has been typed.
     *
     * @param suggestions the completions offered for the word being typed
     * @param args        the words typed so far, the subcommand first
     */
    public static List<String> withWholeStack(List<String> suggestions, String[] args) {
        String typing = args[args.length - 1].toLowerCase(Locale.ROOT);
        if (args.length < 3 || !WHOLE_STACK.startsWith(typing)) {
            return suggestions;
        }
        List<String> all = new ArrayList<>(suggestions);
        all.add(WHOLE_STACK);
        return all;
    }

    /**
     * Runs an edit on one item of the stack in the player's main hand. The edit gets a copy of
     * one item; when it succeeds, that copy goes in the hand and the rest of the stack goes back
     * to the inventory unchanged, dropped at the player's feet when there is no room. When the
     * edit fails, the stack is left as it was. A single item is edited in place.
     *
     * @param held the stack in the player's main hand
     * @param edit the edit, given the item to change
     * @return what the edit returned
     */
    public static ItemEditor.Result editOne(Player player, ItemStack held,
                                            Function<ItemStack, ItemEditor.Result> edit) {
        if (held.getAmount() <= 1) {
            return edit.apply(held);
        }
        ItemStack rest = held.clone();
        rest.setAmount(held.getAmount() - 1);
        ItemStack one = held.clone();
        one.setAmount(1);
        ItemEditor.Result result = edit.apply(one);
        if (ItemEditor.Result.DONE.equals(result)) {
            player.getInventory().setItemInMainHand(one);
            player.getInventory().addItem(rest).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
        return result;
    }
}
