package org.skysongdev.skysongitems.brewing;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.utils.ItemFactory;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.util.Locale;

/**
 * Matches what a player holds against a scoop's {@link BrewScoop#item()}: {@value BrewScoop#HAND},
 * {@code minecraft:<material>} (or a bare material) for a vanilla item, or
 * {@code skysong:<material_id>} for a SkysongItems item.
 */
public final class ScoopItems {
    private static final String SKYSONG = "skysong:";
    private static final String MINECRAFT = "minecraft:";

    private ScoopItems() {
    }

    /**
     * Checks that the scoop item can be matched.
     *
     * @throws IllegalArgumentException when it names no material or no material_id
     */
    public static void requireValid(String item) {
        if (BrewScoop.HAND.equals(item)) {
            return;
        }
        if (item.startsWith(SKYSONG)) {
            if (item.length() == SKYSONG.length()) {
                throw new IllegalArgumentException("'" + item + "' names no material_id");
            }
            return;
        }
        Material material = material(item);
        if (material == null || !material.isItem()) {
            throw new IllegalArgumentException("'" + item + "' is not hand, skysong:<material_id> or an item material");
        }
    }

    /** Whether the held item, which may be null or air for an empty hand, is this scoop. */
    public static boolean matches(BrewScoop scoop, @Nullable ItemStack held) {
        String item = scoop.item();
        boolean empty = held == null || held.isEmpty();
        if (BrewScoop.HAND.equals(item)) {
            return empty;
        }
        if (empty) {
            return false;
        }
        if (item.startsWith(SKYSONG)) {
            return item.substring(SKYSONG.length())
                    .equals(held.getPersistentDataContainer().get(ItemKeys.MATERIAL_ID, PersistentDataType.STRING));
        }
        return held.getType() == material(item) && !ItemFactory.isSkysongItem(held);
    }

    private static @Nullable Material material(String item) {
        String name = item.startsWith(MINECRAFT) ? item.substring(MINECRAFT.length()) : item;
        return Material.matchMaterial(name.toUpperCase(Locale.ROOT));
    }
}
