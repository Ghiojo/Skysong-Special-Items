package org.skysongdev.skysongitems.utils;

import org.skysongdev.skysongitems.api.ExtraLorePosition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Everything drawn around an item's lore sections besides the sections themselves: the
 * trait lists and printable trait lines the item has, and other plugins' lines. At each
 * position the traits' blocks sit closest to their section, heaviest first, and the
 * plugins' lines further out.
 */
final class LoreInserts {
    private final List<TraitListTrait.Drawn> traitLists;
    private final List<PrintedLine> printed;
    private final ExtraLore extras;

    /** A trait's block or printed line at a position, with its weight there. */
    private record Placed(int weight, LoreBlock block, PrintedLine line) {
    }

    private LoreInserts(List<TraitListTrait.Drawn> traitLists, List<PrintedLine> printed, ExtraLore extras) {
        this.traitLists = List.copyOf(traitLists);
        this.printed = List.copyOf(printed);
        this.extras = extras;
    }

    static LoreInserts of(List<TraitListTrait.Drawn> traitLists, List<PrintedLine> printed, ExtraLore extras) {
        return new LoreInserts(traitLists, printed, extras);
    }

    static LoreInserts extrasOnly(ExtraLore extras) {
        return new LoreInserts(List.of(), List.of(), extras);
    }

    /** Whether nothing is drawn but the sections; lines placed after the lore don't count. */
    boolean isEmpty() {
        return traitLists.isEmpty() && extras.isEmpty()
                && printed.stream().allMatch(line -> line.placement().position().section() == null);
    }

    /**
     * The blocks at this position in reading order: the traits' blocks heaviest first, next
     * to their section, and the plugins' lines on the far side of them.
     */
    List<LoreBlock> at(ExtraLorePosition position) {
        List<LoreBlock> traits = traitBlocksAt(position);
        List<LoreBlock> plugins = extras.at(position);
        List<LoreBlock> blocks = new ArrayList<>();
        if (position.isAbove()) {
            blocks.addAll(plugins);
            blocks.addAll(traits);
        } else {
            blocks.addAll(traits);
            blocks.addAll(plugins);
        }
        return blocks;
    }

    /**
     * The trait lists and printed lines at this position, heaviest first, ties in the order
     * they came in; printed lines next to each other become one block.
     */
    private List<LoreBlock> traitBlocksAt(ExtraLorePosition position) {
        List<Placed> placed = new ArrayList<>();
        traitLists.stream().filter(drawn -> drawn.position().equals(position))
                .forEach(drawn -> placed.add(new Placed(drawn.weight(), drawn.block(), null)));
        printed.stream().filter(line -> line.placement().position().equals(position))
                .forEach(line -> placed.add(new Placed(line.placement().weight(), null, line)));
        placed.sort(Comparator.comparingInt(Placed::weight).reversed());
        List<LoreBlock> blocks = new ArrayList<>();
        List<PrintedLine> run = new ArrayList<>();
        for (Placed entry : placed) {
            if (entry.line() != null) {
                run.add(entry.line());
            } else {
                endRun(run, blocks);
                blocks.add(entry.block());
            }
        }
        endRun(run, blocks);
        return blocks;
    }

    private static void endRun(List<PrintedLine> run, List<LoreBlock> blocks) {
        if (!run.isEmpty()) {
            blocks.add(PrintedLine.block(run));
            run.clear();
        }
    }
}
