package org.skysongdev.skysongitems.utils;

import java.util.Locale;

/**
 * How a block of lore lines meets what is drawn right before it on its section's side:
 * after a blank line, on the next line, or on the same line after a separator.
 */
public enum LoreSpacing {
    /** A paragraph of its own, with a blank line between it and its section. */
    PARAGRAPH,
    /** Right against its section, on the next line, as part of the section's paragraph. */
    JOINED,
    /** On the same line as what is drawn next to it, with a separator between them. */
    SAME_LINE;

    /** The spacing a config value names: "joined", "sameline", or anything else for a paragraph. */
    public static LoreSpacing parse(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "joined" -> JOINED;
            case "sameline" -> SAME_LINE;
            default -> PARAGRAPH;
        };
    }

    /** The spacing of a definition that may be joined or on the same line; the same line wins. */
    public static LoreSpacing of(boolean joined, boolean sameLine) {
        if (sameLine) {
            return SAME_LINE;
        }
        return joined ? JOINED : PARAGRAPH;
    }
}
