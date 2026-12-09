package org.skysongdev.skysongitems.components;

import net.kyori.adventure.key.Key;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Values typed as {@code key=value} words, in any order, such as
 * {@code can_sprint=true speed=0.5}. Each one is handed on only when it was typed, so a
 * value left out keeps Minecraft's default.
 */
final class NamedValues {
    private final Map<String, String> typed;
    private final Supplier<InvalidComponentValue> invalid;

    private NamedValues(Map<String, String> typed, Supplier<InvalidComponentValue> invalid) {
        this.typed = typed;
        this.invalid = invalid;
    }

    /**
     * Reads the words, refusing a word that isn't {@code key=value} or names a key not in {@code keys}.
     *
     * @param invalid the error for any mistake, which says what the component takes
     */
    static NamedValues read(Collection<String> keys, List<String> words, Supplier<InvalidComponentValue> invalid) {
        Map<String, String> typed = new HashMap<>();
        for (String word : words) {
            int equals = word.indexOf('=');
            String key = equals < 0 ? "" : word.substring(0, equals).toLowerCase(Locale.ROOT);
            if (!keys.contains(key)) {
                throw invalid.get();
            }
            typed.put(key, word.substring(equals + 1));
        }
        if (typed.isEmpty()) {
            throw invalid.get();
        }
        return new NamedValues(typed, invalid);
    }

    void decimal(String key, float min, float max, Consumer<Float> use) {
        String word = typed.get(key);
        if (word != null) {
            use.accept(Values.decimal(word, min, max).orElseThrow(invalid));
        }
    }

    void wholeNumber(String key, int min, int max, Consumer<Integer> use) {
        String word = typed.get(key);
        if (word != null) {
            use.accept(Values.wholeNumber(word, min, max).orElseThrow(invalid));
        }
    }

    /** Hands on the typed word itself, for values checked by the component. */
    void word(String key, Consumer<String> use) {
        String word = typed.get(key);
        if (word != null) {
            use.accept(word);
        }
    }

    void key(String key, Consumer<Key> use) {
        String word = typed.get(key);
        if (word != null) {
            use.accept(Values.key(word).orElseThrow(invalid));
        }
    }

    void bool(String key, Consumer<Boolean> use) {
        String word = typed.get(key);
        if (word != null) {
            use.accept(Values.bool(word).orElseThrow(invalid));
        }
    }

    /** The {@code key=} words to offer once a value has started, leaving out keys already typed. */
    static List<String> suggestions(List<String> keys, List<String> typed) {
        return keys.stream().map(key -> key + "=")
                .filter(prefix -> typed.stream().noneMatch(word -> word.startsWith(prefix)))
                .toList();
    }
}
