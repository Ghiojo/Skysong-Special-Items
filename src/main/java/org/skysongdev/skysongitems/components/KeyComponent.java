package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import net.kyori.adventure.key.Key;

import java.util.List;

/** A component whose value is a namespaced id, such as {@code tooltip_style}. */
public final class KeyComponent extends ValuedComponent<Key> {
    public KeyComponent(String id, DataComponentType.Valued<Key> type) {
        super(id, type, "an id such as namespace:name");
    }

    @Override
    public Key parse(List<String> words) {
        if (words.size() != 1) {
            throw invalid();
        }
        return Values.key(words.get(0)).orElseThrow(this::invalid);
    }

    @Override
    public String describe(Key value) {
        return value.asString();
    }
}
