package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;

import java.util.List;

/**
 * Lines drawn next to a lore section or after the traits. A joined block sits right
 * against the section it belongs to, with no blank line between them, so it reads as
 * part of that section; a same-line block goes on to share a line with what it meets,
 * after its separator; any other block is a paragraph of its own.
 *
 * @param lines     the lines as drawn on lines of their own
 * @param spacing   how the block meets what is drawn next to it on its section's side
 * @param separator what goes between the block and what it shares a line with
 * @param units     for a same-line block, the pieces that fill the shared line, each kept whole
 * @param rest      for a same-line block, the lines under the shared one
 */
record LoreBlock(List<Component> lines, LoreSpacing spacing, Component separator,
                 List<Component> units, List<Component> rest) {
    LoreBlock {
        lines = List.copyOf(lines);
        units = List.copyOf(units);
        rest = List.copyOf(rest);
    }

    /** A block that is joined or a paragraph, never sharing a line. */
    LoreBlock(List<Component> lines, boolean joined) {
        this(lines, joined ? LoreSpacing.JOINED : LoreSpacing.PARAGRAPH, Component.empty(), List.of(), List.of());
    }

    boolean isSameLine() {
        return spacing == LoreSpacing.SAME_LINE;
    }
}
