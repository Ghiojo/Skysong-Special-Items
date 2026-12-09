package org.skysongdev.skysongitems.apiimpl;

import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.api.ItemAccess;
import org.skysongdev.skysongitems.api.ItemCharges;
import org.skysongdev.skysongitems.api.ItemComponents;
import org.skysongdev.skysongitems.api.ItemHp;
import org.skysongdev.skysongitems.api.ItemLore;
import org.skysongdev.skysongitems.api.ItemProperties;
import org.skysongdev.skysongitems.api.ItemTraits;
import org.skysongdev.skysongitems.api.ItemTags;
import org.skysongdev.skysongitems.api.ItemTimers;
import org.skysongdev.skysongitems.apiimpl.ItemWrites.ItemCheck;
import org.skysongdev.skysongitems.components.ComponentEditor;
import org.skysongdev.skysongitems.timer.TimerActions;
import org.skysongdev.skysongitems.timer.TimerClocks;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.TraitRegistry;
import org.skysongdev.skysongitems.utils.TagRegistry;

/**
 * One way of reading and writing items, built from the plugin's registries and its
 * {@link ItemEditor}. The API offers two: the one items a player holds are edited
 * through, and the detached one for items nobody holds, which differ only in the editor
 * they write through and in the items they accept.
 */
final class ItemAccessImpl implements ItemAccess {
    private final ItemTags tags;
    private final ItemCharges charges;
    private final ItemHp itemHp;
    private final ItemTimers timers;
    private final ItemLore lore;
    private final ItemComponents components;
    // ItemProperties extends ItemTraits, so the one object serves traits() and the deprecated properties().
    @SuppressWarnings("removal")
    private final ItemProperties traits;

    /**
     * What the views read and write through.
     *
     * @param componentEditor writes the editable vanilla components
     * @param clocks  reads the times given to timed writes
     * @param actions the changes timers can make
     */
    record Writers(TagRegistry tagRegistry, TraitRegistry traitRegistry, ItemEditor editor,
                   ComponentEditor componentEditor, TimerClocks clocks, TimerActions actions) {
        private Writers silently() {
            return new Writers(tagRegistry, traitRegistry, editor.silently(), componentEditor.silently(), clocks, actions);
        }
    }

    /** Edits as the {@code /si} commands do: events, lore redraw, SkysongItems items only. */
    static ItemAccessImpl held(Writers writers) {
        return new ItemAccessImpl(writers, ItemCheck.SKYSONG_ITEM);
    }

    /** Stores the value and nothing else, for an item nobody holds. */
    static ItemAccessImpl detached(Writers writers) {
        return new ItemAccessImpl(writers.silently(), ItemCheck.ANY_ITEM);
    }

    private ItemAccessImpl(Writers writers, ItemCheck check) {
        TimedWrites timed = new TimedWrites(writers.clocks());
        this.charges = new ItemChargesImpl(writers.editor(), check, timed);
        this.itemHp = new ItemHpImpl(writers.editor(), check, timed);
        this.timers = new ItemTimersImpl(check, writers.editor(), writers.actions(), timed);
        this.tags = new ItemTagsImpl(writers.tagRegistry(), charges, writers.editor(), check, timed);
        this.traits = new ItemTraitsImpl(writers.traitRegistry(), writers.tagRegistry(), writers.editor(), check, timed);
        this.lore = new ItemLoreImpl(check);
        this.components = new ItemComponentsImpl(writers.componentEditor(), check);
    }

    @Override
    public @NotNull ItemComponents components() {
        return components;
    }

    @Override
    public @NotNull ItemLore lore() {
        return lore;
    }

    @Override
    public @NotNull ItemTags tags() {
        return tags;
    }

    @Override
    public @NotNull ItemCharges charges() {
        return charges;
    }

    @Override
    public @NotNull ItemHp itemHp() {
        return itemHp;
    }

    @Override
    public @NotNull ItemTimers timers() {
        return timers;
    }

    @Override
    public @NotNull ItemTraits traits() {
        return traits;
    }

    @Override
    @SuppressWarnings("removal")
    public @NotNull ItemProperties properties() {
        return traits;
    }
}
