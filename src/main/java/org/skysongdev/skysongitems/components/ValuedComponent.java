package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/** A component that stores a value, read and written with Paper's {@code getData}/{@code setData}. */
public abstract class ValuedComponent<T> extends EditableComponent<T> {
    private final DataComponentType.Valued<T> valued;

    protected ValuedComponent(String id, DataComponentType.Valued<T> type, String usage) {
        super(id, type, usage);
        this.valued = type;
    }

    @Override
    protected final void write(ItemStack item, T value) {
        item.setData(valued, value);
    }

    @Override
    protected final Optional<T> read(ItemStack item) {
        return Optional.ofNullable(item.getData(valued));
    }
}
