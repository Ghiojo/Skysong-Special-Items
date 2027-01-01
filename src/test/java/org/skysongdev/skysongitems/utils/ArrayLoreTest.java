package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Array tag values in lore. Every test configures the string array tag effects, the int tag
 * potency, and the trait list "contents" listing the Food traits after the lore. The items
 * have no lore sections, so their lore starts with two blank lines.
 */
class ArrayLoreTest extends MockBukkitTest {
    private static final List<String> NO_SECTIONS = List.of();

    private SkysongItems plugin;
    private FileConfiguration config;

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
        config = plugin.getConfig();
        config.set("tags.effects.namespace", "effects");
        config.set("tags.effects.type", "string_array");
        config.set("tags.potency.namespace", "potency");
        config.set("tags.potency.type", "int");
        plugin.getTagRegistry().load(config, plugin.getLogger());
        config.createSection("traits");
        config.set("traits.contents.type", "traitlist");
        config.set("traits.contents.traittype", "Display");
        config.set("traits.contents.item", "PAPER");
        config.set("traits.contents.categories", List.of("Food"));
        config.set("traits.contents.position", "after lore");
        config.set("traits.contents.entry", "$name: $ref1");
    }

    /** Configures a trait of this type with the effects and potency value tags, and loads the traits. */
    private void trait(String id, String type, Map<String, Object> settings) {
        config.set("traits." + id + ".type", type);
        config.set("traits." + id + ".traittype", "Food");
        config.set("traits." + id + ".item", "BREAD");
        config.set("traits." + id + ".name", "Stew");
        config.set("traits." + id + ".valuetags", List.of("effects", "potency"));
        settings.forEach((key, value) -> config.set("traits." + id + "." + key, value));
        plugin.getTraitRegistry().load(config, plugin.getLogger());
    }

    private void listSetting(String key, Object value) {
        config.set("traits.contents." + key, value);
        plugin.getTraitRegistry().load(config, plugin.getLogger());
    }

    /** The lore drawn on an item with these traits, these effects and a potency of 2. */
    private static List<String> lore(String traits, List<String> effects) {
        return loreLines(traits, effects).stream()
                .map(line -> PlainTextComponentSerializer.plainText().serialize(line)).toList();
    }

    private static List<Component> loreLines(String traits, List<String> effects) {
        ItemStack item = new ItemStack(Material.BREAD);
        ItemMeta meta = item.getItemMeta();
        ItemData data = ItemData.from(meta);
        data.setLoreSections(NO_SECTIONS);
        data.setTraitsText(traits);
        meta.getPersistentDataContainer().set(ItemKeys.named("effects"), PersistentDataType.LIST.strings(), effects);
        meta.getPersistentDataContainer().set(ItemKeys.named("potency"), PersistentDataType.INTEGER, 2);
        item.setItemMeta(meta);
        return ItemLoreRenderer.refresh(item).getItemMeta().lore();
    }

    @Test
    void aPrintableTraitJoinsTheValuesByItsSeparator() {
        trait("stew", "printable", Map.of("printable", "Effects: $1 ($2)", "arrayseparator", " / "));

        assertEquals(List.of("", "", "Effects: Haste / Fire resistance (2)"), lore("stew", List.of("Haste", "Fire resistance")));
    }

    @Test
    void aPrintableTraitShownAsEntriesPrintsItsLineForEachValue() {
        trait("stew", "printable", Map.of("printable", "$1 $2", "arrays", "entries"));

        assertEquals(List.of("", "", "Haste 2", "Fire resistance 2"), lore("stew", List.of("Haste", "Fire resistance")));
    }

    @Test
    void aPrintableTraitShownAsASublistPrintsItsLineWithoutTheArrayThenEachValue() {
        trait("stew", "printable", Map.of("printable", "Effects $1(x$2):", "arrays", "sublist", "subentry", " * $value"));

        assertEquals(List.of("", "", "Effects(x2):", " * Haste", " * Fire resistance"),
                lore("stew", List.of("Haste", "Fire resistance")));
    }

    @Test
    void aPrintableTraitWhoseArrayIsEmptyPrintsNothing() {
        trait("stew", "printable", Map.of("printable", "Effects: $1", "arrays", "sublist"));

        assertEquals(List.of("", ""), lore("stew", List.of()), "only the blank lines of an item without sections");
    }

    @Test
    void aTraitListJoinsTheValuesAndLeavesOutAGroupWhoseArrayIsEmpty() {
        trait("stew", "base", Map.of("listentry", "$name{: $ref1}"));

        assertEquals(List.of("", "", "Stew: Haste, Fire resistance"), lore("stew;contents", List.of("Haste", "Fire resistance")));
        assertEquals(List.of("", "", "Stew"), lore("stew;contents", List.of()));
    }

    @Test
    void aTraitListShownAsEntriesListsTheTraitOncePerValue() {
        trait("stew", "base", Map.of());
        listSetting("arrays", "entries");

        assertEquals(List.of("", "", "Stew: Haste", "Stew: Fire resistance"), lore("stew;contents", List.of("Haste", "Fire resistance")));
    }

    @Test
    void aTraitsOwnArraySettingsWinOverItsList() {
        trait("stew", "base", Map.of("listarrays", "sublist", "listsubentry", "  > $value"));

        assertEquals(List.of("", "", "Stew:", "  > Haste", "  > Fire resistance"),
                lore("stew;contents", List.of("Haste", "Fire resistance")));
    }

    @Test
    void anInlineListShowsASublistAsEntries() {
        trait("stew", "base", Map.of("listentry", "$ref1"));
        listSetting("arrays", "sublist");
        listSetting("layout", "inline");

        assertEquals(List.of("", "", "Haste, Fire resistance"), lore("stew;contents", List.of("Haste", "Fire resistance")));
    }

    @Test
    void longPrintedLinesWrapBetweenWordsAtTheLoresLetterLimit() {
        trait("stew", "printable", Map.of("printable", "Effects: $1", "arrays", "sublist"));

        assertEquals(List.of("", "", "Effects:", "  - Resistance to fire, frost, poison and",
                        "lightning", "  - Haste"),
                lore("stew", List.of("Resistance to fire, frost, poison and lightning", "Haste")),
                "each line stays within 45 letters and its own line");
    }

    @Test
    void aWrappedPrintedLineKeepsItsColourOnTheNextLine() {
        trait("stew", "printable", Map.of("printable", "<red>Effects: $1"));

        List<Component> lines = loreLines("stew", List.of("Resistance to fire, frost, poison and lightning"));

        assertEquals("and lightning", PlainTextComponentSerializer.plainText().serialize(lines.getLast()));
        assertEquals(List.of(NamedTextColor.RED), colours(lines.getLast()));
    }

    /** The colour of every piece of text on this line. */
    private static List<TextColor> colours(Component line) {
        return SharedLine.words(line).stream()
                .flatMap(word -> word.children().stream())
                .map(piece -> piece.style().color()).distinct().toList();
    }
}
