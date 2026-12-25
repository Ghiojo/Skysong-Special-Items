package org.skysongdev.skysongitems.utils;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.ListPersistentDataType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.api.TagType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Writes tag values of the types a tag can have: int, float, bool, string, and arrays of
 * each. Used by {@link ItemEditor}.
 */
final class TagValues {
    /** The most values an array tag holds. */
    static final int MAX_ELEMENTS = 64;

    private TagValues() {
    }

    /** Reads one value of an array from text; null when the text isn't one. */
    @FunctionalInterface
    private interface ElementParser<T> {
        T parse(String text);
    }

    /**
     * Parses the value, in the {@link TagText text form} {@code /si tag set} takes, as the
     * tag's type and writes it. Nothing is written when the value doesn't parse, or when the
     * type isn't one of the four.
     */
    static ItemEditor.Result write(PersistentDataContainer container, NamespacedKey key, PersistentDataType<?, ?> type, String text) {
        return write(container, key, type, text, false);
    }

    /**
     * Same as {@link #write(PersistentDataContainer, NamespacedKey, PersistentDataType, String)};
     * an array that is {@code distinct} keeps only the first of values given twice.
     */
    static ItemEditor.Result write(PersistentDataContainer container, NamespacedKey key, PersistentDataType<?, ?> type,
                                   String text, boolean distinct) {
        if (TagTypes.isArray(type)) {
            return writeArray(container, key, TagTypes.of(type), TagText.elements(text), distinct);
        }
        String value = TagText.unquote(text);
        if (PersistentDataType.INTEGER.equals(type)) {
            return writeInt(container, key, value);
        }
        if (PersistentDataType.BOOLEAN.equals(type)) {
            return writeBoolean(container, key, value);
        }
        if (PersistentDataType.FLOAT.equals(type)) {
            return writeFloat(container, key, value);
        }
        if (PersistentDataType.STRING.equals(type)) {
            container.set(key, PersistentDataType.STRING, value);
        }
        return ItemEditor.Result.DONE;
    }

    /**
     * Adds the amount, times the given count, to a number tag; a negative amount takes it
     * off. A tag the item doesn't have counts as 0, and the result never goes below 0.
     * Nothing is written when the amount doesn't parse as the tag's type or the tag isn't
     * a number.
     */
    static ItemEditor.Result add(PersistentDataContainer container, NamespacedKey key, PersistentDataType<?, ?> type,
                                 String amount, long times) {
        if (PersistentDataType.INTEGER.equals(type)) {
            return addInt(container, key, amount, times);
        }
        if (PersistentDataType.FLOAT.equals(type)) {
            return addFloat(container, key, amount, times);
        }
        return ItemEditor.Result.NOT_NUMERIC;
    }

    private static ItemEditor.Result addInt(PersistentDataContainer container, NamespacedKey key, String amount, long times) {
        try {
            long current = container.getOrDefault(key, PersistentDataType.INTEGER, 0);
            long total = current + timesOver(Integer.parseInt(amount), times);
            container.set(key, PersistentDataType.INTEGER, (int) Math.clamp(total, 0, Integer.MAX_VALUE));
            return ItemEditor.Result.DONE;
        } catch (NumberFormatException e) {
            return ItemEditor.Result.NOT_A_NUMBER;
        }
    }

    /** The amount times the count, held at the ends of a long instead of overflowing. */
    private static long timesOver(long amount, long times) {
        try {
            return Math.multiplyExact(amount, times);
        } catch (ArithmeticException e) {
            return amount < 0 ? Long.MIN_VALUE / 2 : Long.MAX_VALUE / 2;
        }
    }

    private static ItemEditor.Result addFloat(PersistentDataContainer container, NamespacedKey key, String amount, long times) {
        try {
            double total = container.getOrDefault(key, PersistentDataType.FLOAT, 0f) + (double) Float.parseFloat(amount) * times;
            container.set(key, PersistentDataType.FLOAT, (float) Math.clamp(total, 0, Float.MAX_VALUE));
            return ItemEditor.Result.DONE;
        } catch (NumberFormatException e) {
            return ItemEditor.Result.NOT_A_NUMBER;
        }
    }

    /**
     * Writes these values as the array tag's, parsed as its element type, at most
     * {@link #MAX_ELEMENTS} of them. Nothing is written when one doesn't parse.
     */
    static ItemEditor.Result writeArray(PersistentDataContainer container, NamespacedKey key, TagType type,
                                        List<String> elements, boolean distinct) {
        List<String> values = distinct ? List.copyOf(new LinkedHashSet<>(elements)) : elements;
        if (values.size() > MAX_ELEMENTS) {
            return ItemEditor.Result.TOO_MANY_VALUES;
        }
        return switch (type) {
            case INT_ARRAY -> writeList(container, key, PersistentDataType.LIST.integers(), values,
                    TagValues::parseInt, ItemEditor.Result.NOT_A_NUMBER);
            case FLOAT_ARRAY -> writeList(container, key, PersistentDataType.LIST.floats(), values,
                    TagValues::parseFloat, ItemEditor.Result.NOT_A_NUMBER);
            case BOOL_ARRAY -> writeList(container, key, PersistentDataType.LIST.booleans(), values,
                    TagValues::parseBoolean, ItemEditor.Result.NOT_A_BOOLEAN);
            default -> writeList(container, key, PersistentDataType.LIST.strings(), values,
                    text -> text, ItemEditor.Result.DONE);
        };
    }

    private static <T> ItemEditor.Result writeList(PersistentDataContainer container, NamespacedKey key,
                                                   ListPersistentDataType<?, T> type, List<String> values,
                                                   ElementParser<T> parser, ItemEditor.Result invalid) {
        List<T> parsed = new ArrayList<>();
        for (String value : values) {
            T element = parser.parse(value);
            if (element == null) {
                return invalid;
            }
            parsed.add(element);
        }
        container.set(key, type, parsed);
        return ItemEditor.Result.DONE;
    }

    /** One value of an array of this element type read from text, or null when it isn't one. */
    static Object parseElement(TagType elementType, String text) {
        return switch (elementType) {
            case INT -> parseInt(text);
            case FLOAT -> parseFloat(text);
            case BOOL -> parseBoolean(text);
            default -> text;
        };
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Float parseFloat(String text) {
        try {
            return Float.parseFloat(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Boolean parseBoolean(String text) {
        if ("true".equalsIgnoreCase(text)) {
            return Boolean.TRUE;
        }
        return "false".equalsIgnoreCase(text) ? Boolean.FALSE : null;
    }

    /**
     * Writes the type's empty value: 0, 0.0, false, an empty text or an empty array. Does
     * nothing for any other type.
     */
    static void writeEmpty(PersistentDataContainer container, NamespacedKey key, PersistentDataType<?, ?> type) {
        if (TagTypes.isArray(type)) {
            writeArray(container, key, TagTypes.of(type), List.of(), false);
        } else if (PersistentDataType.STRING.equals(type)) {
            container.set(key, PersistentDataType.STRING, "");
        } else if (PersistentDataType.INTEGER.equals(type)) {
            container.set(key, PersistentDataType.INTEGER, 0);
        } else if (PersistentDataType.FLOAT.equals(type)) {
            container.set(key, PersistentDataType.FLOAT, 0.0f);
        } else if (PersistentDataType.BOOLEAN.equals(type)) {
            container.set(key, PersistentDataType.BOOLEAN, false);
        }
    }

    private static ItemEditor.Result writeInt(PersistentDataContainer container, NamespacedKey key, String value) {
        try {
            container.set(key, PersistentDataType.INTEGER, Integer.parseInt(value));
            return ItemEditor.Result.DONE;
        } catch (NumberFormatException e) {
            return ItemEditor.Result.NOT_A_NUMBER;
        }
    }

    private static ItemEditor.Result writeFloat(PersistentDataContainer container, NamespacedKey key, String value) {
        try {
            container.set(key, PersistentDataType.FLOAT, Float.parseFloat(value));
            return ItemEditor.Result.DONE;
        } catch (NumberFormatException e) {
            return ItemEditor.Result.NOT_A_NUMBER;
        }
    }

    private static ItemEditor.Result writeBoolean(PersistentDataContainer container, NamespacedKey key, String value) {
        if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
            return ItemEditor.Result.NOT_A_BOOLEAN;
        }
        container.set(key, PersistentDataType.BOOLEAN, "true".equalsIgnoreCase(value));
        return ItemEditor.Result.DONE;
    }
}
