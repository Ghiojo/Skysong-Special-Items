package org.skysongdev.skysongitems.utils;

import org.skysongdev.skysongitems.api.ExtraLorePosition;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything drawn around an item's lore sections besides the sections themselves: the
 * trait lists the item has and other plugins' lines. At each position the trait lists
 * sit closest to their section and the plugins' lines further out.
 */
final class LoreInserts {
    private final List<TraitListTrait.Drawn> traitLists;
    private final ExtraLore extras;

    private LoreInserts(List<TraitListTrait.Drawn> traitLists, ExtraLore extras) {
        this.traitLists = List.copyOf(traitLists);
        this.extras = extras;
    }

    static LoreInserts of(List<TraitListTrait.Drawn> traitLists, ExtraLore extras) {
        return new LoreInserts(traitLists, extras);
    }

    static LoreInserts extrasOnly(ExtraLore extras) {
        return new LoreInserts(List.of(), extras);
    }

    boolean isEmpty() {
        return traitLists.isEmpty() && extras.isEmpty();
    }

    /**
     * The blocks at this position in reading order: trait lists heaviest first, next to
     * their section, and the plugins' lines on the far side of them.
     */
    List<LoreBlock> at(ExtraLorePosition position) {
        List<LoreBlock> lists = traitLists.stream().filter(drawn -> drawn.position().equals(position))
                .map(TraitListTrait.Drawn::block).toList();
        List<LoreBlock> plugins = extras.at(position).stream().map(LoreBlock::paragraph).toList();
        List<LoreBlock> blocks = new ArrayList<>();
        if (position.isAbove()) {
            blocks.addAll(plugins);
            blocks.addAll(lists);
        } else {
            blocks.addAll(lists);
            blocks.addAll(plugins);
        }
        return blocks;
    }
}
