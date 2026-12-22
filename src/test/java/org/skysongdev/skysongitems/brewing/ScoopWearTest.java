package org.skysongdev.skysongitems.brewing;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.testsupport.TaggedItems;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scoops wear down by their HP or charges, and can be used up at 0. */
class ScoopWearTest extends MockBukkitTest {
    private ScoopWear wear;
    private PlayerMock player;

    @BeforeEach
    void loadPlugin() {
        SkysongItems plugin = loadTestPlugin();
        wear = new ScoopWear(plugin::getItemEditor);
        player = server.addPlayer();
    }

    private static BrewScoop ladle(BrewScoop.Meter uses, boolean consume) {
        return new BrewScoop("ladle", "minecraft:bowl", Set.of(), null, new BrewScoop.Wear(uses, 2, consume));
    }

    private static ItemStack withCharges(int charges) {
        return TaggedItems.of(Material.BOWL)
                .with(ItemKeys.CHARGES, PersistentDataType.INTEGER, charges)
                .with(ItemKeys.MAX_CHARGES, PersistentDataType.INTEGER, 4)
                .build();
    }

    private static int charges(ItemStack item) {
        return item.getPersistentDataContainer().getOrDefault(ItemKeys.CHARGES, PersistentDataType.INTEGER, -1);
    }

    @Test
    void eachUseTakesTheCostOffAndTooLittleLeftRefuses() {
        ItemStack item = withCharges(3);
        BrewScoop scoop = ladle(BrewScoop.Meter.CHARGES, false);

        assertTrue(wear.canUse(scoop, item));
        wear.wear(scoop, item, player);

        assertEquals(1, charges(item));
        assertFalse(wear.canUse(scoop, item));
    }

    @Test
    void aScoopReachingZeroIsUsedUpOnlyWhenItsWearSaysSo() {
        ItemStack kept = withCharges(2);
        ItemStack consumed = withCharges(2);

        wear.wear(ladle(BrewScoop.Meter.CHARGES, false), kept, player);
        wear.wear(ladle(BrewScoop.Meter.CHARGES, true), consumed, player);

        assertEquals(1, kept.getAmount());
        assertEquals(0, consumed.getAmount());
    }

    @Test
    void anItemWithoutWhatItsWearUsesNeverWears() {
        ItemStack item = withCharges(3);
        BrewScoop scoop = ladle(BrewScoop.Meter.HP, true);

        assertTrue(wear.canUse(scoop, item));
        wear.wear(scoop, item, player);

        assertEquals(3, charges(item));
        assertEquals(1, item.getAmount());
    }
}
