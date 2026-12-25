package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.List;

/**
 * The line a printable trait prints on an item, with where it goes. Printable lines next to
 * each other at one position share a paragraph, as one block that meets what is before it
 * the way the first of them says.
 *
 * @param placement where the line goes, how it meets what is next to it, and its weight
 * @param line      the line as drawn
 */
record PrintedLine(TraitListTrait.Placement placement, Component line) {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    /** These lines, in order, as one block spaced like the first. */
    static LoreBlock block(List<PrintedLine> run) {
        TraitListTrait.Placement first = run.getFirst().placement();
        List<Component> lines = run.stream().map(PrintedLine::line).toList();
        if (first.spacing() != LoreSpacing.SAME_LINE) {
            return new LoreBlock(lines, first.spacing() == LoreSpacing.JOINED);
        }
        Component separator = MINI_MESSAGE.deserialize(first.listSeparator())
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
        return new LoreBlock(lines, LoreSpacing.SAME_LINE, separator, SharedLine.words(lines.getFirst()),
                lines.subList(1, lines.size()));
    }
}
