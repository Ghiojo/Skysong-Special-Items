package org.skysongdev.skysongitems.components;

import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;

import java.util.Locale;
import java.util.Optional;

/** Reads the words of a component value, each check returning empty for a word that isn't one. */
final class Values {
    private Values() {
    }

    static Optional<Integer> wholeNumber(String word, int min, int max) {
        try {
            int value = Integer.parseInt(word);
            return value >= min && value <= max ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    static Optional<Float> decimal(String word, float min, float max) {
        try {
            float value = Float.parseFloat(word);
            return value >= min && value <= max ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    static Optional<Boolean> bool(String word) {
        String lower = word.toLowerCase(Locale.ROOT);
        if ("true".equals(lower) || "false".equals(lower)) {
            return Optional.of(Boolean.parseBoolean(lower));
        }
        return Optional.empty();
    }

    /** A namespaced id; one without a namespace is a {@code minecraft} one. */
    static Optional<Key> key(String word) {
        try {
            return Optional.of(Key.key(word.toLowerCase(Locale.ROOT)));
        } catch (InvalidKeyException e) {
            return Optional.empty();
        }
    }

    /** A number as staff would type it: {@code 2.5}, and {@code 1} rather than {@code 1.0}. */
    static String describe(float value) {
        return value == Math.rint(value) && !Float.isInfinite(value)
                ? String.valueOf((long) value) : String.valueOf(value);
    }
}
