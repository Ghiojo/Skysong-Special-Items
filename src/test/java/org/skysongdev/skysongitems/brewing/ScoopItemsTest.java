package org.skysongdev.skysongitems.brewing;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.testsupport.TaggedItems;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a player holds is matched against a scoop's item. */
class ScoopItemsTest extends MockBukkitTest {
    private static BrewScoop scoop(String item) {
        return new BrewScoop("scoop", item, Set.of(), null, null);
    }

    private static ItemStack skysongBowl(String materialId) {
        return TaggedItems.of(Material.BOWL)
                .with(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION)
                .with(ItemKeys.MATERIAL_ID, PersistentDataType.STRING, materialId)
                .build();
    }

    @Test
    void handMatchesOnlyAnEmptyHand() {
        assertTrue(ScoopItems.matches(scoop(BrewScoop.HAND), new ItemStack(Material.AIR)));
        assertTrue(ScoopItems.matches(scoop(BrewScoop.HAND), null));
        assertFalse(ScoopItems.matches(scoop(BrewScoop.HAND), new ItemStack(Material.BOWL)));
    }

    @Test
    void aVanillaScoopMatchesItsMaterialButNotSkysongItemsOfIt() {
        assertTrue(ScoopItems.matches(scoop("minecraft:bowl"), new ItemStack(Material.BOWL)));
        assertFalse(ScoopItems.matches(scoop("minecraft:bowl"), skysongBowl("ladle")));
        assertFalse(ScoopItems.matches(scoop("minecraft:bowl"), null));
    }

    @Test
    void aSkysongScoopMatchesItsMaterialId() {
        assertTrue(ScoopItems.matches(scoop("skysong:ladle"), skysongBowl("ladle")));
        assertFalse(ScoopItems.matches(scoop("skysong:ladle"), skysongBowl("spoon")));
        assertFalse(ScoopItems.matches(scoop("skysong:ladle"), new ItemStack(Material.BOWL)));
    }

    @Test
    void requireValidRefusesItemsThatCantBeMatched() {
        assertDoesNotThrow(() -> ScoopItems.requireValid("bowl"));
        assertThrows(IllegalArgumentException.class, () -> ScoopItems.requireValid("skysong:"));
        assertThrows(IllegalArgumentException.class, () -> ScoopItems.requireValid("minecraft:water"));
        assertThrows(IllegalArgumentException.class, () -> ScoopItems.requireValid("minecraft:nothing"));
    }
}
