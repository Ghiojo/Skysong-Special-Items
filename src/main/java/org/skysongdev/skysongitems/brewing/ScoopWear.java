package org.skysongdev.skysongitems.brewing;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.api.event.ItemChangeCause;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.util.function.Supplier;

/**
 * Wears scoops down as their {@link BrewScoop.Wear} says. A scoop without wear, or a scoop
 * item without the HP or charges its wear uses, never wears.
 */
public final class ScoopWear {
    private final Supplier<ItemEditor> editor;

    public ScoopWear(Supplier<ItemEditor> editor) {
        this.editor = editor;
    }

    /** Whether the scoop item has enough left for one more use. */
    public boolean canUse(BrewScoop scoop, ItemStack item) {
        BrewScoop.Wear wear = scoop.wear();
        if (wear == null) {
            return true;
        }
        Integer left = left(wear, item);
        return left == null || left >= wear.cost();
    }

    /**
     * Takes one use off the scoop item, which the player holds, and uses it up when it
     * reaches 0 and its wear says so. Call only after {@link #canUse} said yes.
     */
    public void wear(BrewScoop scoop, ItemStack item, Player holder) {
        BrewScoop.Wear wear = scoop.wear();
        if (wear == null || left(wear, item) == null) {
            return;
        }
        ItemEditor scooping = editor.get().editedBy(holder, ItemChangeCause.SCOOPED);
        if (wear.uses() == BrewScoop.Meter.HP) {
            scooping.addItemHp(item, -wear.cost());
        } else {
            scooping.addCharges(item, -wear.cost(), true);
        }
        Integer after = left(wear, item);
        if (wear.consumeWhenEmpty() && after != null && after <= 0) {
            item.setAmount(item.getAmount() - 1);
        }
    }

    private static Integer left(BrewScoop.Wear wear, ItemStack item) {
        return item.getPersistentDataContainer().get(
                wear.uses() == BrewScoop.Meter.HP ? ItemKeys.ITEM_HP : ItemKeys.CHARGES, PersistentDataType.INTEGER);
    }
}
