package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.skysongdev.skysongitems.api.ExtraLorePosition;
import org.skysongdev.skysongitems.api.LoreSection;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays an item's lore out in paragraphs: its shown lore sections, and the trait lists and
 * other plugins' lines above or below them or after the traits, with a blank line between
 * paragraphs. A joined block has no blank line between it and its section.
 */
final class LoreLayout {
    private static final char SHOWN = '0';
    private static final String NO_HIDDEN_SECTIONS = "000";
    private static final LoreSection[] SECTIONS = LoreSection.values();

    private LoreLayout() {
    }

    /** Lines that follow the previous ones straight away, or after a blank line. */
    private record Paragraph(List<Component> lines, boolean joinsPrevious) {
    }

    /**
     * The lines of these lore sections, the hidden ones left out, with the inserted blocks
     * placed above or below a section where they belong. A section's blocks show even when
     * the item hides the section, but then join nothing.
     */
    static List<Component> sections(List<String> sections, String deletedLines, LoreInserts inserts) {
        if (inserts.isEmpty()) {
            return TextParser.TranslateToLore(sections, deletedLines);
        }
        String hidden = deletedLines == null || deletedLines.isEmpty() ? NO_HIDDEN_SECTIONS : deletedLines;
        List<Paragraph> paragraphs = new ArrayList<>();
        for (int index = 0; index < Math.max(sections.size(), SECTIONS.length); index++) {
            boolean shown = index < sections.size() && isShown(hidden, index);
            boolean joinsNext = addAbove(paragraphs, inserts, index, shown);
            if (shown) {
                List<Component> lines = TextParser.TranslateToLore(List.of(sections.get(index)), String.valueOf(SHOWN));
                paragraphs.add(new Paragraph(lines, joinsNext));
            }
            addBelow(paragraphs, inserts, index, shown);
        }
        return joined(paragraphs);
    }

    /** Adds the blocks above the section; returns whether the last one joins the section. */
    private static boolean addAbove(List<Paragraph> paragraphs, LoreInserts inserts, int index, boolean shown) {
        boolean joinsNext = false;
        if (index < SECTIONS.length) {
            for (LoreBlock block : inserts.at(ExtraLorePosition.above(SECTIONS[index]))) {
                paragraphs.add(new Paragraph(block.lines(), joinsNext));
                joinsNext = shown && block.joined();
            }
        }
        return joinsNext;
    }

    private static void addBelow(List<Paragraph> paragraphs, LoreInserts inserts, int index, boolean shown) {
        if (index < SECTIONS.length) {
            for (LoreBlock block : inserts.at(ExtraLorePosition.below(SECTIONS[index]))) {
                paragraphs.add(new Paragraph(block.lines(), shown && block.joined()));
            }
        }
    }

    private static boolean isShown(String hidden, int index) {
        return index >= hidden.length() || hidden.charAt(index) == SHOWN;
    }

    private static List<Component> joined(List<Paragraph> paragraphs) {
        List<Component> lines = new ArrayList<>();
        for (Paragraph paragraph : paragraphs) {
            if (!lines.isEmpty() && !paragraph.joinsPrevious()) {
                lines.add(Component.empty());
            }
            lines.addAll(paragraph.lines());
        }
        return lines;
    }

    /**
     * Adds the blocks that go after the traits at the end, each a paragraph of its own
     * unless it is joined to the lines before it.
     */
    static void appendAfterTraits(List<Component> lore, LoreInserts inserts) {
        for (LoreBlock block : inserts.at(ExtraLorePosition.afterTraits())) {
            if (!block.joined() && !lore.isEmpty() && !isBlank(lore.getLast())) {
                lore.add(Component.empty());
            }
            lore.addAll(block.lines());
        }
    }

    private static boolean isBlank(Component line) {
        return PlainTextComponentSerializer.plainText().serialize(line).isEmpty();
    }
}
