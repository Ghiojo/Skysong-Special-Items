package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Enchantable;

import java.util.List;

/** {@code enchantable}: the item's enchanting table value, a whole number from 1. */
public final class EnchantableComponent extends ValuedComponent<Enchantable> {
    public EnchantableComponent() {
        super("enchantable", DataComponentTypes.ENCHANTABLE, "a whole number from 1");
    }

    @Override
    public Enchantable parse(List<String> words) {
        if (words.size() != 1) {
            throw invalid();
        }
        return Enchantable.enchantable(Values.wholeNumber(words.get(0), 1, Integer.MAX_VALUE).orElseThrow(this::invalid));
    }

    @Override
    public String describe(Enchantable value) {
        return String.valueOf(value.value());
    }
}
