package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;

import java.util.List;

/** A component whose value is a decimal number in a range, such as {@code minimum_attack_charge}. */
public final class DecimalComponent extends ValuedComponent<Float> {
    private final float min;
    private final float max;

    public DecimalComponent(String id, DataComponentType.Valued<Float> type, float min, float max) {
        super(id, type, "a number from " + Values.describe(min) + " to " + Values.describe(max));
        this.min = min;
        this.max = max;
    }

    @Override
    public Float parse(List<String> words) {
        if (words.size() != 1) {
            throw invalid();
        }
        return Values.decimal(words.get(0), min, max).orElseThrow(this::invalid);
    }

    @Override
    public String describe(Float value) {
        return Values.describe(value);
    }
}
