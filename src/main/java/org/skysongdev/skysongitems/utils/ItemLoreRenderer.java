package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.api.ExtraLorePosition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * Rebuilds an item's lore and display name from the data stored on it: its
 * lore sections, its trait lists, its printable traits and its rename traits.
 */
public final class ItemLoreRenderer {
    private ItemLoreRenderer() {
    }

    /**
     * Refreshes the lore and name of the item in place and returns it. The lore
     * is only rewritten when the item has traits or other plugins' lines, and the
     * name only when it has traits. Returns null for a missing item.
     */
    public static ItemStack refresh(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        ItemData data = ItemData.from(meta);
        ExtraLore extras = ExtraLore.read(meta.getPersistentDataContainer());
        if (data.hasTraits()) {
            List<String> traitIds = data.getTraits();
            LoreInserts inserts = LoreInserts.of(traitLists(meta, traitIds), printedLines(item, traitIds), extras);
            List<Component> lore = sectionLines(meta, data.getLoreSections(), inserts);
            lore.add(getPlugin().getMiniMessage().deserialize(""));
            LoreLayout.appendAt(lore, inserts, ExtraLorePosition.afterLore());
            LoreLayout.appendAt(lore, inserts, ExtraLorePosition.afterTraits());
            applyRenameTraits(meta, item, traitIds);
            meta.lore(lore);
        } else if (!extras.isEmpty()) {
            renderSections(meta, data.getLoreSections());
        }
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Redraws the item's lore from what it stores, even when it has neither traits nor
     * other plugins' lines, as when the last of those lines was just removed. Items
     * without stored lore are left alone.
     */
    public static void redraw(ItemStack item) {
        if (ItemData.from(item.getItemMeta()).hasTraits()) {
            refresh(item);
        } else if (item.getPersistentDataContainer().has(ItemKeys.LORE, PersistentDataType.STRING)) {
            ItemMeta meta = item.getItemMeta();
            renderSections(meta, ItemData.from(meta).getLoreSections());
            item.setItemMeta(meta);
        }
    }

    /**
     * Rewrites the lore from the stored lore sections and the display name from
     * the stored name, without any trait lines or tags. {@link #refresh}
     * leaves items without traits alone, so call this when an item loses
     * its last trait.
     */
    public static void renderWithoutTraits(ItemMeta meta) {
        renderSections(meta, ItemData.from(meta).getLoreSections());
        applyStoredName(meta);
    }

    /**
     * Rewrites the lore from these lore sections, leaving out the sections the item
     * hides, without trait lines but with other plugins' lines. Every place that writes
     * an item's lore goes through here or {@link #refresh}, so the lore is always laid
     * out the same way.
     */
    public static void renderSections(ItemMeta meta, List<String> sections) {
        LoreInserts inserts = LoreInserts.extrasOnly(ExtraLore.read(meta.getPersistentDataContainer()));
        List<Component> lore = sectionLines(meta, sections, inserts);
        LoreLayout.appendAt(lore, inserts, ExtraLorePosition.afterLore());
        LoreLayout.appendAt(lore, inserts, ExtraLorePosition.afterTraits());
        meta.lore(lore);
    }

    /** The lines these lore sections and the blocks around them show on the item. */
    private static List<Component> sectionLines(ItemMeta meta, List<String> sections, LoreInserts inserts) {
        return LoreLayout.sections(sections, ItemData.from(meta).getDeletedLines(), inserts);
    }

    /** The item's trait lists, drawn from the traits and tag values it has now. */
    private static List<TraitListTrait.Drawn> traitLists(ItemMeta meta, List<String> traitIds) {
        TraitListTrait.TagValueReader values =
                TraitListTrait.TagValueReader.of(meta.getPersistentDataContainer(), getPlugin().getTagRegistry());
        return TraitListTrait.drawAll(traitIds, getPlugin().getTraitRegistry(), values);
    }

    /** The lines of each printable trait, heaviest first, with where they go. */
    private static List<PrintedLine> printedLines(ItemStack item, List<String> traitIds) {
        List<PrintedLine> lines = new ArrayList<>();
        for (PrintableTrait trait : printableTraitsByWeight(traitIds)) {
            printed(item, trait).forEach(line -> lines.add(new PrintedLine(trait.getPlacement(), line)));
        }
        return lines;
    }

    /** The item's printable traits, heaviest first; traits of equal weight keep their order. */
    static List<PrintableTrait> printableTraitsByWeight(List<String> traitIds) {
        List<PrintableTrait> printable = new ArrayList<>();
        for (String traitId : traitIds) {
            if (getPlugin().getTraitRegistry().get(traitId) instanceof PrintableTrait trait) {
                printable.add(trait);
            }
        }
        printable.sort(Comparator.comparingInt(PrintableTrait::getWeight).reversed());
        return printable;
    }

    /** The lines a printable trait prints on the item; a brew score line needs TheBrewingProject
     * and a brew that matches a recipe. */
    private static List<Component> printed(ItemStack item, PrintableTrait trait) {
        if (trait instanceof BreweryPrintableTrait brewTrait) {
            return getPlugin().getBrewingProject().isEmpty() ? List.of()
                    : Optional.ofNullable(brewTrait.getBrewedPrinting(item)).stream().toList();
        }
        return trait.printedLines(item).stream().map(text -> getPlugin().getMiniMessage().deserialize(text)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.byBoolean(false))).toList();
    }

    /** Rebuilds the display name from the stored name, prefixed by the tag of each rename trait. */
    private static void applyRenameTraits(ItemMeta meta, ItemStack item, List<String> traitIds) {
        applyStoredName(meta);
        for (String traitId : traitIds) {
            if (getPlugin().getTraitRegistry().get(traitId) instanceof RenameTrait trait && item.getItemMeta().displayName() != null) {
                String newName = meta.getPersistentDataContainer().get(ItemKeys.NAME, PersistentDataType.STRING);
                newName = TextParser.translateHexColorCodes("&#", "", newName);
                newName = TextParser.translateColorCodes(newName);
                meta.displayName(nameComponent(trait.getTag() + " " + newName));
            }
        }
    }

    /** Sets the display name to the stored name, if the item has one. */
    private static void applyStoredName(ItemMeta meta) {
        String storedName = meta.getPersistentDataContainer().get(ItemKeys.NAME, PersistentDataType.STRING);
        if (storedName != null) {
            meta.displayName(nameComponent(TextParser.translateColorCodes(TextParser.translateHexColorCodes("&#", "", storedName))));
        }
    }

    private static Component nameComponent(String miniMessage) {
        return getPlugin().getMiniMessage().deserialize(miniMessage)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.byBoolean(false));
    }
}
