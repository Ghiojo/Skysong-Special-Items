package org.skysongdev.skysongitems.testsupport;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.mockbukkit.mockbukkit.inventory.ItemStackMock;

/**
 * An item that keeps its data components when copied. MockBukkit 4.116.3 drops them in
 * {@code clone}, which the mock inventory calls on every get and set, so a plain mock item
 * in a player's hand would lose every component a command sets.
 */
public final class DataKeepingItem extends ItemStackMock {
    public DataKeepingItem(Material material) {
        super(material);
    }

    @Override
    @SuppressWarnings("unchecked")
    public ItemStack clone() {
        DataKeepingItem copy = new DataKeepingItem(getType());
        copy.setAmount(getAmount());
        copy.setItemMeta(getItemMeta());
        for (DataComponentType type : RegistryAccess.registryAccess().getRegistry(RegistryKey.DATA_COMPONENT_TYPE)) {
            if (type instanceof DataComponentType.Valued<?> valued && hasData(type)) {
                copy.setData((DataComponentType.Valued<Object>) valued, getData(valued));
            } else if (type instanceof DataComponentType.NonValued flag && hasData(type)) {
                copy.setData(flag);
            } else if (isDataOverridden(type)) {
                copy.unsetData(type);
            }
        }
        return copy;
    }
}
