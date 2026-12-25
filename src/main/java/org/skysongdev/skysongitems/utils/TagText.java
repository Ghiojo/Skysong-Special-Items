package org.skysongdev.skysongitems.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The text form of tag values, as {@code /si tag set} takes them and timers store them.
 * Double quotes group text that holds spaces, and inside or outside them {@code \"} stands
 * for a quote and {@code \\} for a backslash; any other backslash is kept as it is. So
 * {@code "Fire Resistance"} is one value, and {@code \"hi\"} is the text {@code "hi"}.
 *
 * <p>An array is its values with commas between them, such as
 * {@code regeneration,"fire resistance"}; a value that holds a comma is quoted, and
 * {@code []} is an empty array.
 */
public final class TagText {
    private static final char QUOTE = '"';
    private static final char ESCAPE = '\\';
    private static final char COMMA = ',';
    /** The text of an empty array. */
    public static final String EMPTY_ARRAY = "[]";

    private TagText() {
    }

    /**
     * The command arguments split again where a space falls outside quotes, each piece kept as
     * typed, quotes included; empty when a quote is left open.
     */
    public static Optional<String[]> tokens(String[] args) {
        String line = String.join(" ", args);
        List<String> tokens = new ArrayList<>();
        StringBuilder token = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < line.length(); index++) {
            char letter = line.charAt(index);
            if (isEscape(line, index)) {
                token.append(letter).append(line.charAt(++index));
            } else if (letter == ' ' && !quoted) {
                tokens.add(token.toString());
                token.setLength(0);
            } else {
                quoted ^= letter == QUOTE;
                token.append(letter);
            }
        }
        tokens.add(token.toString());
        return quoted ? Optional.empty() : Optional.of(tokens.toArray(String[]::new));
    }

    /** The value this text stands for: quotes taken away and escapes read. */
    public static String unquote(String text) {
        StringBuilder value = new StringBuilder();
        for (int index = 0; index < text.length(); index++) {
            char letter = text.charAt(index);
            if (isEscape(text, index)) {
                value.append(text.charAt(++index));
            } else if (letter != QUOTE) {
                value.append(letter);
            }
        }
        return value.toString();
    }

    /** The text that stands for this value, quoted when it holds a space and escaped where it must be. */
    public static String quote(String value) {
        String escaped = escapeAll(value);
        return value.chars().anyMatch(Character::isWhitespace) || value.isEmpty() ? QUOTE + escaped + QUOTE : escaped;
    }

    private static String escapeAll(String value) {
        StringBuilder escaped = new StringBuilder();
        for (char letter : value.toCharArray()) {
            if (letter == QUOTE || letter == ESCAPE) {
                escaped.append(ESCAPE);
            }
            escaped.append(letter);
        }
        return escaped.toString();
    }

    /** The values of an array in text form, each unquoted; none for {@link #EMPTY_ARRAY}. */
    public static List<String> elements(String text) {
        if (EMPTY_ARRAY.equals(text.trim())) {
            return List.of();
        }
        List<String> elements = new ArrayList<>();
        int start = 0;
        boolean quoted = false;
        for (int index = 0; index < text.length(); index++) {
            char letter = text.charAt(index);
            if (isEscape(text, index)) {
                index++;
            } else if (letter == COMMA && !quoted) {
                elements.add(unquote(text.substring(start, index)));
                start = index + 1;
            } else {
                quoted ^= letter == QUOTE;
            }
        }
        elements.add(unquote(text.substring(start)));
        return elements;
    }

    /** The text form of an array holding these values, in order. */
    public static String ofArray(List<?> values) {
        if (values.isEmpty()) {
            return EMPTY_ARRAY;
        }
        StringBuilder text = new StringBuilder();
        for (Object value : values) {
            if (!text.isEmpty()) {
                text.append(COMMA);
            }
            text.append(quoteElement(String.valueOf(value)));
        }
        return text.toString();
    }

    /** A stored value as players read it: an array's values with ", " between them. */
    public static String display(Object value) {
        if (value instanceof List<?> values) {
            return String.join(", ", values.stream().map(String::valueOf).toList());
        }
        return String.valueOf(value);
    }

    /** One value of an array, quoted when it could otherwise be read as more or other than itself. */
    private static String quoteElement(String value) {
        boolean plain = !value.isEmpty() && value.chars().noneMatch(letter -> Character.isWhitespace(letter) || letter == COMMA)
                && !EMPTY_ARRAY.equals(value) && value.charAt(0) != '#';
        return plain ? escapeAll(value) : QUOTE + escapeAll(value) + QUOTE;
    }

    /** Whether a backslash at this index escapes the quote or backslash after it. */
    private static boolean isEscape(String text, int index) {
        if (text.charAt(index) != ESCAPE || index + 1 >= text.length()) {
            return false;
        }
        char next = text.charAt(index + 1);
        return next == QUOTE || next == ESCAPE;
    }
}
