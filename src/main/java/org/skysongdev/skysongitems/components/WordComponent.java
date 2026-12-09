package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A component whose value is one word from a fixed set, such as {@code rarity} or
 * {@code enchantment_glint_override}.
 */
public final class WordComponent<T> extends ValuedComponent<T> {
    private final Map<String, T> values;

    /** @param values each word staff type, in the order they are offered, with the value it stands for */
    public WordComponent(String id, DataComponentType.Valued<T> type, Map<String, T> values) {
        super(id, type, String.join(" / ", values.keySet()));
        this.values = values;
    }

    @Override
    public T parse(List<String> words) {
        if (words.size() != 1) {
            throw invalid();
        }
        T value = values.get(words.get(0).toLowerCase(Locale.ROOT));
        if (value == null) {
            throw invalid();
        }
        return value;
    }

    @Override
    public String describe(T value) {
        return values.entrySet().stream().filter(entry -> entry.getValue().equals(value))
                .map(Map.Entry::getKey).findFirst().orElse(String.valueOf(value));
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return typed.size() <= 1 ? List.copyOf(values.keySet()) : List.of();
    }
}
