package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;

import java.util.List;

/**
 * Lines drawn next to a lore section or after the traits. A joined block sits right
 * against the section it belongs to, with no blank line between them, so it reads as
 * part of that section; any other block is a paragraph of its own.
 */
record LoreBlock(List<Component> lines, boolean joined) {
    LoreBlock {
        lines = List.copyOf(lines);
    }

    static LoreBlock paragraph(List<Component> lines) {
        return new LoreBlock(lines, false);
    }
}
