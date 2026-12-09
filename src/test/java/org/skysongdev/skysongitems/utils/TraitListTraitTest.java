package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.ExtraLorePosition;
import org.skysongdev.skysongitems.api.LoreSection;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Trait lists drawn in the lore. Every test configures the weapon traits agile, finesse,
 * lethal (referencing the string tag lethal_dice) and deadly (referencing deadly_dice),
 * and the magic trait warded, before the trait lists it needs.
 */
class TraitListTraitTest extends MockBukkitTest {
    private static final List<String> SECTIONS = List.of("physical", "functional", "skill");

    private SkysongItems plugin;
    private FileConfiguration config;

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
        config = plugin.getConfig();
        config.set("tags.lethal_dice.namespace", "lethal_dice");
        config.set("tags.lethal_dice.type", "string");
        config.set("tags.deadly_dice.namespace", "deadly_dice");
        config.set("tags.deadly_dice.type", "string");
        plugin.getTagRegistry().load(config, plugin.getLogger());
        config.createSection("traits");
        trait("agile", "Weapon", "Agile");
        trait("finesse", "weapon", "Finesse");
        trait("lethal", "Weapon", "Lethal");
        config.set("traits.lethal.valuetags", List.of("lethal_dice"));
        trait("deadly", "Weapon", "Deadly");
        config.set("traits.deadly.valuetags", List.of("deadly_dice"));
        trait("warded", "Magic", "Warded");
    }

    private void trait(String id, String category, String name) {
        config.set("traits." + id + ".type", "base");
        config.set("traits." + id + ".traittype", category);
        config.set("traits." + id + ".item", "STONE");
        config.set("traits." + id + ".name", name);
    }

    /** Configures a trait list of the Weapon category with these settings, and loads the traits. */
    private void traitList(String id, Map<String, Object> settings) {
        config.set("traits." + id + ".type", "traitlist");
        config.set("traits." + id + ".traittype", "Display");
        config.set("traits." + id + ".item", "PAPER");
        config.set("traits." + id + ".name", "Weapon traits");
        config.set("traits." + id + ".categories", List.of("Weapon"));
        settings.forEach((key, value) -> config.set("traits." + id + "." + key, value));
        plugin.getTraitRegistry().load(config, plugin.getLogger());
    }

    private static ItemStack drawn(String traits, Map<String, String> strings) {
        return drawn(SECTIONS, traits, strings);
    }

    private static ItemStack drawn(List<String> sections, String traits, Map<String, String> strings) {
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        ItemData data = ItemData.from(meta);
        data.setLoreSections(sections);
        data.setTraitsText(traits);
        strings.forEach((tag, value) ->
                meta.getPersistentDataContainer().set(ItemKeys.named(tag), PersistentDataType.STRING, value));
        item.setItemMeta(meta);
        return ItemLoreRenderer.refresh(item);
    }

    private static List<String> lore(ItemStack item) {
        return lore(item.getItemMeta().lore());
    }

    private static List<String> lore(List<Component> lines) {
        return lines.stream().map(line -> PlainTextComponentSerializer.plainText().serialize(line)).toList();
    }

    @Test
    void listsTheItemsTraitsOfItsCategoriesInConfigOrderAboveItsSection() {
        traitList("weapon_traits", Map.of("position", "above functional", "header", "Weapon traits:"));

        ItemStack item = drawn("finesse;warded;weapon_traits;agile", Map.of());

        assertEquals(List.of("physical", "", "Weapon traits:", "Agile", "Finesse", "", "functional", "", "skill", ""),
                lore(item), "category matched ignoring case; magic traits and the list itself left out");
    }

    @Test
    void linesTakeTheColourOfTheirSection() {
        traitList("weapon_traits", Map.of("position", "below skill"));

        Component line = drawn("agile;weapon_traits", Map.of()).getItemMeta().lore().get(6);

        assertEquals("<!italic><#81A871>Agile", MiniMessage.miniMessage().serialize(line));
    }

    @Test
    void aJoinedListHasNoBlankLineBetweenItAndItsSection() {
        traitList("above", Map.of("position", "before function", "spacing", "joined"));
        traitList("below", Map.of("position", "below functional", "spacing", "joined", "entry", "- $name"));

        ItemStack item = drawn("agile;above;below", Map.of());

        assertEquals(List.of("physical", "", "Agile", "functional", "- Agile", "", "skill", ""), lore(item));
    }

    @Test
    void aListAboveAHiddenSectionStillShowsButJoinsNothing() {
        traitList("weapon_traits", Map.of("position", "above functional", "spacing", "joined"));
        ItemStack item = drawn("agile;weapon_traits", Map.of());
        ItemMeta meta = item.getItemMeta();
        ItemData.from(meta).setDeletedLines("010");
        item.setItemMeta(meta);

        assertEquals(List.of("physical", "", "Agile", "", "skill", ""), lore(ItemLoreRenderer.refresh(item)));
    }

    @Test
    void listsAboveAHiddenSectionStillShareTheirLine() {
        traitList("weapons", Map.of("position", "before function", "layout", "inline", "header", "Traits:", "weight", 2));
        traitList("magic", Map.of("position", "before function", "categories", List.of("Magic"), "header", "Magic:",
                "layout", "inline", "spacing", "sameline", "weight", 1));
        ItemStack item = drawn("agile;warded;weapons;magic", Map.of());
        ItemMeta meta = item.getItemMeta();
        ItemData.from(meta).setDeletedLines("010");
        item.setItemMeta(meta);

        assertEquals(List.of("physical", "", "Traits: Agile | Magic: Warded", "", "skill"),
                lore(ItemLoreRenderer.refresh(item)).subList(0, 5));
    }

    @Test
    void inlineEntriesShareLinesWrappedAt45Letters() {
        traitList("weapon_traits", Map.of("position", "after traits", "layout", "inline", "header", "Weapon traits:"));
        trait("vicious", "Weapon", "Vicious");
        trait("versatile", "Weapon", "Versatile");
        trait("reach", "Weapon", "Reach");
        plugin.getTraitRegistry().load(config, plugin.getLogger());

        ItemStack item = drawn("agile;finesse;lethal;vicious;versatile;reach;weapon_traits", Map.of());

        assertEquals(List.of("Weapon traits: Agile, Finesse, Lethal,", "Vicious, Versatile, Reach"),
                lore(item).subList(6, 8));
    }

    @Test
    void aSameLineListSharesALineWithTheListBeforeIt() {
        traitList("weapons", Map.of("position", "below physical", "layout", "inline", "weight", 5));
        traitList("magic", Map.of("position", "below physical", "categories", List.of("Magic"), "spacing", "sameline"));

        ItemStack item = drawn("agile;finesse;warded;weapons;magic", Map.of());

        assertEquals(List.of("physical", "", "Agile, Finesse | Warded", "", "functional"), lore(item).subList(0, 5));
    }

    @Test
    void belowASectionASameLineListGoesOnFromItsLastLineHeaderFirst() {
        traitList("weapon_traits", Map.of("position", "below functional", "spacing", "sameline",
                "listseparator", " <dark_gray>-</dark_gray> ", "header", "Weapon:"));

        ItemStack item = drawn("agile;finesse;weapon_traits", Map.of());

        assertEquals(List.of("functional - Weapon:", "Agile", "Finesse", "", "skill"), lore(item).subList(2, 7),
                "one entry per line: only the first line is shared");
    }

    @Test
    void aSharedLineWrapsBetweenWholeEntriesWithoutTheSeparatorOnTheNewLine() {
        traitList("weapon_traits", Map.of("position", "below physical", "spacing", "sameline", "layout", "inline"));
        trait("vicious", "Weapon", "Vicious");
        trait("versatile", "Weapon", "Versatile");
        trait("reach", "Weapon", "Reach");
        plugin.getTraitRegistry().load(config, plugin.getLogger());

        ItemStack item = drawn("agile;finesse;lethal;vicious;versatile;reach;weapon_traits", Map.of());

        assertEquals(List.of("physical | Agile, Finesse, Lethal, Vicious,", "Versatile, Reach", ""),
                lore(item).subList(0, 3));
    }

    @Test
    void aboveASectionTheSectionGoesOnFromASameLineListWrappingBetweenWords() {
        traitList("weapon_traits", Map.of("position", "above functional", "spacing", "sameline"));
        List<String> sections = List.of("physical", "<red>Its edge</red> never dulls, and its hilt stays warm\nfunctional", "skill");

        List<Component> lore = drawn(sections, "agile;weapon_traits", Map.of()).getItemMeta().lore();

        assertEquals(List.of("physical", "", "Agile | Its edge never dulls, and its hilt", "stays warm", "functional", ""),
                lore(lore).subList(0, 6));
        assertTrue(MiniMessage.miniMessage().serialize(lore.get(2)).contains("<red>Its</red>"),
                "the section's words keep their style");
    }

    @Test
    void refsShowTheTraitsTagValuesAndDropWhenThereIsNone() {
        traitList("weapon_traits", Map.of("position", "after traits", "layout", "inline", "entry", "$name $ref1 $ref2"));

        ItemStack item = drawn("lethal;deadly;weapon_traits", Map.of("lethal_dice", "1d6", "deadly_dice", ""));

        assertEquals("Lethal 1d6, Deadly", lore(item).getLast());
    }

    @Test
    void settingOrRemovingAListedTraitsTagRedrawsItsValue() {
        traitList("weapon_traits", Map.of("position", "after traits", "entry", "$name $ref1"));
        ItemStack item = drawn("lethal;weapon_traits", Map.of("lethal_dice", ""));
        ItemEditor editor = plugin.getItemEditor();

        editor.setTag(item, "lethal_dice", "1d6");
        String withValue = lore(item).getLast();
        editor.removeTag(item, "lethal_dice");

        assertEquals("Lethal 1d6", withValue);
        assertEquals("Lethal", lore(item).getLast());
    }

    @Test
    void aTraitsOwnListEntryReplacesTheListsAndDropsABraceGroupMissingAValue() {
        config.set("tags.charging_distance.namespace", "charging_distance");
        config.set("tags.charging_distance.type", "string");
        config.set("tags.charging_dice.namespace", "charging_dice");
        config.set("tags.charging_dice.type", "string");
        plugin.getTagRegistry().load(config, plugin.getLogger());
        trait("charging", "Weapon", "Charging");
        config.set("traits.charging.valuetags", List.of("charging_distance", "charging_dice"));
        config.set("traits.charging.listentry", "$name $ref1{, $ref2}");
        config.set("traits.agile.listentry", "{$name}");
        traitList("weapon_traits", Map.of("position", "after traits", "prefix", "- ", "entry", "$name $ref1"));

        ItemStack full = drawn("charging;lethal;agile;weapon_traits",
                Map.of("charging_distance", "30", "charging_dice", "2d6", "lethal_dice", "1d6"));
        ItemStack noDice = drawn("charging;weapon_traits", Map.of("charging_distance", "30"));

        assertEquals(List.of("- {Agile}", "- Lethal 1d6", "- Charging 30, 2d6"), lore(full).subList(6, 9),
                "braces without a $ref print as written");
        assertEquals("- Charging 30", lore(noDice).getLast());
    }

    @Test
    void aListWithNothingToListDrawsNothing() {
        traitList("weapon_traits", Map.of("position", "above functional", "header", "Weapon traits:"));

        ItemStack item = drawn("warded;weapon_traits", Map.of());

        assertEquals(List.of("physical", "", "functional", "", "skill", ""), lore(item));
    }

    @Test
    void heavierListsAtOnePositionComeFirst() {
        traitList("light", Map.of("position", "below physical", "header", "Light", "weight", 1));
        traitList("heavy", Map.of("position", "below physical", "header", "Heavy", "weight", 5));

        ItemStack item = drawn("agile;light;heavy", Map.of());

        assertEquals(List.of("physical", "", "Heavy", "Agile", "", "Light", "Agile", "", "functional"),
                lore(item).subList(0, 9));
    }

    @Test
    void positionsAcceptSectionAndCommandNames() {
        assertEquals(Optional.of(ExtraLorePosition.above(LoreSection.SKILL)), TraitListConfig.parsePosition("Before skilldesc"));
        assertEquals(Optional.of(ExtraLorePosition.below(LoreSection.PHYSICAL)), TraitListConfig.parsePosition("after physical"));
        assertEquals(Optional.of(ExtraLorePosition.afterTraits()), TraitListConfig.parsePosition("after traits"));
        assertEquals(Optional.empty(), TraitListConfig.parsePosition("inside functional"));
    }
}
