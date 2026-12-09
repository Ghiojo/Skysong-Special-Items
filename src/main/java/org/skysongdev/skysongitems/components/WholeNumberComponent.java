package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;

import java.util.List;

/** A component whose value is a whole number in a range, such as {@code max_stack_size}. */
public final class WholeNumberComponent extends ValuedComponent<Integer> {
    private final int min;
    private final int max;

    public WholeNumberComponent(String id, DataComponentType.Valued<Integer> type, int min, int max) {
        super(id, type, max == Integer.MAX_VALUE ? "a whole number from " + min : "a whole number from " + min + " to " + max);
        this.min = min;
        this.max = max;
    }

    @Override
    public Integer parse(List<String> words) {
        if (words.size() != 1) {
            throw invalid();
        }
        return Values.wholeNumber(words.get(0), min, max).orElseThrow(this::invalid);
    }

    @Override
    public String describe(Integer value) {
        return String.valueOf(value);
    }
}
