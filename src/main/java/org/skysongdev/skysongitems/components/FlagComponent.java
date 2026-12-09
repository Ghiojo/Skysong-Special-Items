package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;

/**
 * A component that is either on an item or not, such as {@code unbreakable}. It takes no value,
 * or {@code on}, which is how {@code /si component view} shows it.
 */
public final class FlagComponent extends EditableComponent<Boolean> {
    /** How a flag on an item is shown. */
    public static final String ON = "on";
    private final DataComponentType.NonValued flag;

    public FlagComponent(String id, DataComponentType.NonValued type) {
        super(id, type, "");
        this.flag = type;
    }

    @Override
    public Boolean parse(List<String> words) {
        if (words.size() > 1 || (words.size() == 1 && !ON.equalsIgnoreCase(words.get(0)))) {
            throw invalid();
        }
        return Boolean.TRUE;
    }

    @Override
    public String describe(Boolean value) {
        return ON;
    }

    @Override
    protected void write(ItemStack item, Boolean value) {
        item.setData(flag);
    }

    @Override
    protected Optional<Boolean> read(ItemStack item) {
        return item.hasData(flag) ? Optional.of(Boolean.TRUE) : Optional.empty();
    }
}
