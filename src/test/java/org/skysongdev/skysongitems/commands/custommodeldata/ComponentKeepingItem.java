package org.skysongdev.skysongitems.commands.custommodeldata;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.mockbukkit.mockbukkit.inventory.ItemStackMock;
import org.mockbukkit.mockbukkit.inventory.meta.ItemMetaMock;
import org.mockbukkit.mockbukkit.inventory.meta.components.CustomModelDataComponentMock;

/**
 * An item that keeps its custom model data component. MockBukkit 4.116.3 drops that
 * component whenever it copies item meta, which {@code getItemMeta} and {@code setItemMeta}
 * both do, so a plain mock item would lose every change {@code /si cmd} makes.
 */
final class ComponentKeepingItem extends ItemStackMock {
    private ItemMeta storedMeta;

    ComponentKeepingItem() {
        super(Material.STONE);
    }

    private ComponentKeepingItem(ComponentKeepingItem item) {
        this();
        storedMeta = copy(item.storedMeta);
    }

    @Override
    public ItemMeta getItemMeta() {
        return storedMeta == null ? new ItemMetaMock() : copy(storedMeta);
    }

    @Override
    public boolean setItemMeta(ItemMeta meta) {
        storedMeta = copy(meta);
        return true;
    }

    @Override
    public boolean hasItemMeta() {
        return storedMeta != null;
    }

    @Override
    public ItemStack clone() {
        return new ComponentKeepingItem(this);
    }

    private static ItemMeta copy(ItemMeta meta) {
        if (meta == null) {
            return null;
        }
        ItemMeta copy = new ItemMetaMock(meta);
        if (meta.hasCustomModelDataComponent()) {
            copy.setCustomModelDataComponent(
                    CustomModelDataComponentMock.deserialize(meta.getCustomModelDataComponent().serialize()));
        }
        return copy;
    }
}
