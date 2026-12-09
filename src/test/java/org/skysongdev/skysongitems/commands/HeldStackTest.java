package org.skysongdev.skysongitems.commands;

import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.ItemEditor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that an edit through {@link HeldStack} changes one item of the held stack. */
class HeldStackTest extends MockBukkitTest {
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        player = server.addPlayer();
    }

    /** Renames the item it is given, standing in for a charges or HP change. */
    private static ItemEditor.Result rename(ItemStack item) {
        item.editMeta(meta -> meta.setDisplayName("used"));
        return ItemEditor.Result.DONE;
    }

    private ItemStack holdStack(int amount) {
        ItemStack stack = new ItemStack(Material.APPLE, amount);
        player.getInventory().setItemInMainHand(stack);
        return player.getInventory().getItemInMainHand();
    }

    @Test
    void aSuccessfulEditChangesOneItemAndGivesTheRestBackUnchanged() {
        ItemStack held = holdStack(3);

        HeldStack.editOne(player, held, HeldStackTest::rename);

        ItemStack inHand = player.getInventory().getItemInMainHand();
        assertEquals(1, inHand.getAmount());
        assertEquals("used", inHand.getItemMeta().getDisplayName());
        ItemStack rest = player.getInventory().getItem(1);
        assertEquals(2, rest.getAmount());
        assertFalse(rest.getItemMeta().hasDisplayName());
    }

    @Test
    void aFailedEditLeavesTheStackAsItWas() {
        ItemStack held = holdStack(3);

        ItemEditor.Result result = HeldStack.editOne(player, held, item -> ItemEditor.Result.NOT_CHARGED);

        assertSame(ItemEditor.Result.NOT_CHARGED, result);
        assertEquals(3, player.getInventory().getItemInMainHand().getAmount());
        assertTrue(player.getInventory().getItem(1) == null || player.getInventory().getItem(1).isEmpty());
    }

    @Test
    void theRestIsDroppedWhenTheInventoryIsFull() {
        // Every slot, as MockBukkit's addItem also fills the armor and off-hand slots.
        for (int slot = 1; slot < player.getInventory().getSize(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }
        ItemStack held = holdStack(3);

        HeldStack.editOne(player, held, HeldStackTest::rename);

        List<Item> dropped = player.getWorld().getEntitiesByClass(Item.class).stream().toList();
        assertEquals(1, dropped.size());
        assertEquals(2, dropped.get(0).getItemStack().getAmount());
    }

    @Test
    void aFinalStackWordIsReadAndTakenOff() {
        String[] args = {"2", "Stack"};

        assertTrue(HeldStack.asksForWholeStack(args));
        assertArrayEquals(new String[]{"2"}, HeldStack.withoutWholeStack(args));
        assertFalse(HeldStack.asksForWholeStack(new String[]{"2"}));
    }
}
