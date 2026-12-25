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
 * paragraphs. A joined block has no blank line between it and its section, and a
 * same-line block shares a line with it, after the block's separator.
 */
final class LoreLayout {
    private static final char SHOWN = '0';
    private static final String NO_HIDDEN_SECTIONS = "000";
    private static final LoreSection[] SECTIONS = LoreSection.values();

    private LoreLayout() {
    }

    /** How a paragraph meets the lines before it, and what goes between them on a shared line. */
    private record Gap(LoreSpacing spacing, Component separator) {
        static final Gap PARAGRAPH = new Gap(LoreSpacing.PARAGRAPH, Component.empty());

        static Gap of(LoreBlock block) {
            return new Gap(block.spacing(), block.separator());
        }

        /** This gap where a shared line cannot be: the same line becomes the next line. */
        Gap withoutSharedLine() {
            return spacing == LoreSpacing.SAME_LINE ? new Gap(LoreSpacing.JOINED, separator) : this;
        }
    }

    /**
     * Lines that follow the previous ones after a blank line, straight away, or on the same
     * line: then the units fill that line and the rest go under it.
     */
    private record Paragraph(List<Component> lines, Gap gap, List<Component> units, List<Component> rest) {
        static Paragraph of(LoreBlock block, Gap gap) {
            return new Paragraph(block.lines(), gap, block.units(), block.rest());
        }

        /** A section's lines; on a shared line, the words of its first line fill it. */
        static Paragraph section(List<Component> lines, Gap gap) {
            if (gap.spacing() != LoreSpacing.SAME_LINE || lines.isEmpty()) {
                return new Paragraph(lines, gap, List.of(), List.of());
            }
            return new Paragraph(lines, gap, SharedLine.words(lines.getFirst()), lines.subList(1, lines.size()));
        }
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
            Gap sectionGap = addAbove(paragraphs, inserts, index, shown);
            if (shown) {
                List<Component> lines = TextParser.TranslateToLore(List.of(sections.get(index)), String.valueOf(SHOWN));
                paragraphs.add(Paragraph.section(lines, sectionGap));
            }
            addBelow(paragraphs, inserts, index, shown);
        }
        return joined(paragraphs);
    }

    /**
     * Adds the blocks above the section and returns how the section meets the last one. A
     * same-line block shares a line with the block before it, and the last block's own
     * spacing says how the section meets it, the section going on from a same-line block's
     * last line. Blocks meet each other the same way whether or not the section is shown.
     */
    private static Gap addAbove(List<Paragraph> paragraphs, LoreInserts inserts, int index, boolean shown) {
        Gap towardNext = Gap.PARAGRAPH;
        if (index < SECTIONS.length) {
            boolean first = true;
            for (LoreBlock block : inserts.at(ExtraLorePosition.above(SECTIONS[index]))) {
                Gap gap = !first && block.isSameLine() ? Gap.of(block) : towardNext.withoutSharedLine();
                paragraphs.add(Paragraph.of(block, gap));
                towardNext = Gap.of(block);
                first = false;
            }
        }
        return shown ? towardNext : Gap.PARAGRAPH;
    }

    /**
     * Adds the blocks below the section. The first meets the section only when it is shown;
     * the others meet the block before them either way.
     */
    private static void addBelow(List<Paragraph> paragraphs, LoreInserts inserts, int index, boolean shown) {
        if (index < SECTIONS.length) {
            boolean meetsSomething = shown;
            for (LoreBlock block : inserts.at(ExtraLorePosition.below(SECTIONS[index]))) {
                paragraphs.add(Paragraph.of(block, meetsSomething ? Gap.of(block) : Gap.PARAGRAPH));
                meetsSomething = true;
            }
        }
    }

    private static boolean isShown(String hidden, int index) {
        return index >= hidden.length() || hidden.charAt(index) == SHOWN;
    }

    private static List<Component> joined(List<Paragraph> paragraphs) {
        List<Component> lines = new ArrayList<>();
        for (Paragraph paragraph : paragraphs) {
            switch (paragraph.gap().spacing()) {
                case SAME_LINE -> SharedLine.append(lines, paragraph.gap().separator(), paragraph.units(), paragraph.rest());
                case JOINED -> lines.addAll(paragraph.lines());
                default -> { // PARAGRAPH
                    if (!lines.isEmpty()) {
                        lines.add(Component.empty());
                    }
                    lines.addAll(paragraph.lines());
                }
            }
        }
        return lines;
    }

    /**
     * Adds the blocks at a position after the sections, after the lore or after the traits,
     * at the end: each a paragraph of its own unless it is joined to the lines before it or
     * goes on from their last line.
     */
    static void appendAt(List<Component> lore, LoreInserts inserts, ExtraLorePosition position) {
        for (LoreBlock block : inserts.at(position)) {
            if (block.isSameLine()) {
                SharedLine.append(lore, block.separator(), block.units(), block.rest());
                continue;
            }
            if (block.spacing() == LoreSpacing.PARAGRAPH && !lore.isEmpty() && !isBlank(lore.getLast())) {
                lore.add(Component.empty());
            }
            lore.addAll(block.lines());
        }
    }

    private static boolean isBlank(Component line) {
        return PlainTextComponentSerializer.plainText().serialize(line).isEmpty();
    }
}
