package org.skysongdev.skysongitems.utils;

import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.persistence.PersistentDataContainer;
import org.skysongdev.skysongitems.api.TagType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Adds one value to an array tag or takes one off it, as {@code /si tag add} and
 * {@code /si tag reduce} do. A value is given in the {@link TagText text form}; for a
 * removal, an unquoted {@code #2} names the array's second value instead.
 */
final class ArrayEdits {
    private static final char POSITION = '#';

    private ArrayEdits() {
    }

    /**
     * Adds the value at the end, as many times as given, within the array's limit. A distinct
     * array that already has the value is left alone.
     */
    static ItemEditor.Result add(PersistentDataContainer container, TagRegistry.RegisteredTag tag, String text,
                                 long times, boolean distinct) {
        Optional<String> value = canonical(tag, TagText.unquote(text));
        if (value.isEmpty()) {
            return invalidValue(tag);
        }
        List<String> values = stored(container, tag);
        if (distinct && values.contains(value.get())) {
            return ItemEditor.Result.ALREADY_PRESENT;
        }
        long copies = distinct ? 1 : Math.min(times, TagValues.MAX_ELEMENTS + 1L);
        for (long copy = 0; copy < copies; copy++) {
            values.add(value.get());
        }
        return TagValues.writeArray(container, tag.key(), elementsType(tag), values, distinct);
    }

    /**
     * Takes off the last occurrence of the value, or the value at a {@code #} position, as
     * many times as given.
     *
     * @return {@link ItemEditor.Result#MISSING} when the array doesn't have it
     */
    static ItemEditor.Result remove(PersistentDataContainer container, TagRegistry.RegisteredTag tag, String text, long times) {
        List<String> values = stored(container, tag);
        ItemEditor.Result result = ItemEditor.Result.MISSING;
        for (long removal = 0; removal < times; removal++) {
            Optional<Integer> index = indexOf(values, tag, text);
            if (index.isEmpty()) {
                break;
            }
            values.remove((int) index.get());
            result = ItemEditor.Result.DONE;
        }
        if (ItemEditor.Result.DONE.equals(result)) {
            TagValues.writeArray(container, tag.key(), elementsType(tag), values, false);
        } else if (canonicalTarget(tag, text).isEmpty()) {
            return invalidValue(tag);
        }
        return result;
    }

    /** The value a removal of this text would take off, in text form; empty when there is none. */
    static Optional<String> removedValue(PersistentDataContainerView container, TagRegistry.RegisteredTag tag, String text) {
        List<String> values = stored(container, tag);
        return indexOf(values, tag, text).map(index -> TagText.ofArray(List.of(values.get(index))));
    }

    private static Optional<Integer> indexOf(List<String> values, TagRegistry.RegisteredTag tag, String text) {
        Optional<Integer> position = position(text);
        if (position.isPresent()) {
            int index = position.get() - 1;
            return index >= 0 && index < values.size() ? Optional.of(index) : Optional.empty();
        }
        return canonical(tag, TagText.unquote(text)).map(values::lastIndexOf).filter(index -> index >= 0);
    }

    /** The 1-based position an unquoted {@code #n} names, or empty for any other text. */
    private static Optional<Integer> position(String text) {
        if (text.length() < 2 || text.charAt(0) != POSITION) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(text.substring(1)));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** A position, or the value as the array stores it; empty when the value isn't of its type. */
    private static Optional<String> canonicalTarget(TagRegistry.RegisteredTag tag, String text) {
        return position(text).isPresent() ? Optional.of(text) : canonical(tag, TagText.unquote(text));
    }

    /** The value as the array stores it, such as 1.5 for 1.50; empty when it isn't of the array's type. */
    private static Optional<String> canonical(TagRegistry.RegisteredTag tag, String value) {
        return Optional.ofNullable(TagValues.parseElement(elementsType(tag).elementType(), value)).map(String::valueOf);
    }

    private static List<String> stored(PersistentDataContainerView container, TagRegistry.RegisteredTag tag) {
        Object value = container.has(tag.key(), tag.type()) ? container.get(tag.key(), tag.type()) : null;
        List<String> values = new ArrayList<>();
        if (value instanceof List<?> list) {
            list.forEach(element -> values.add(String.valueOf(element)));
        }
        return values;
    }

    private static TagType elementsType(TagRegistry.RegisteredTag tag) {
        return TagTypes.of(tag.type());
    }

    private static ItemEditor.Result invalidValue(TagRegistry.RegisteredTag tag) {
        return TagType.BOOL.equals(elementsType(tag).elementType()) ? ItemEditor.Result.NOT_A_BOOLEAN : ItemEditor.Result.NOT_A_NUMBER;
    }
}
