package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * The line a printable trait prints on an item, with where it goes. Printable lines next to
 * each other at one position share a paragraph, as one block that meets what is before it
 * the way the first of them says. A line longer than the lore's letter limit wraps between words.
 *
 * @param placement where the line goes, how it meets what is next to it, and its weight
 * @param line      the line as drawn
 */
record PrintedLine(TraitListTrait.Placement placement, Component line) {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    /**
     * These lines, in order, as one block spaced like the first, each wrapped at
     * {@link TextParser#MAX_CHARACTERS} letters without cutting a word.
     */
    static LoreBlock block(List<PrintedLine> run) {
        TraitListTrait.Placement first = run.getFirst().placement();
        List<Component> lines = run.stream().map(PrintedLine::line).toList();
        if (!LoreSpacing.SAME_LINE.equals(first.spacing())) {
            return new LoreBlock(wrapped(lines), LoreSpacing.JOINED.equals(first.spacing()));
        }
        Component separator = MINI_MESSAGE.deserialize(first.listSeparator())
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
        return new LoreBlock(wrapped(lines), LoreSpacing.SAME_LINE, separator, SharedLine.words(lines.getFirst()),
                wrapped(lines.subList(1, lines.size())));
    }

    /** Each line split between words onto as many lines as keep it within the letter limit. */
    private static List<Component> wrapped(List<Component> lines) {
        List<Component> wrapped = new ArrayList<>();
        for (Component line : lines) {
            List<Component> pieces = new ArrayList<>();
            SharedLine.append(pieces, Component.empty(), SharedLine.words(line), List.of());
            wrapped.addAll(pieces);
        }
        return wrapped;
    }
}
