package org.skysongdev.skysongitems.registration;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.api.ExtraLorePosition;
import org.skysongdev.skysongitems.api.LoreSection;
import org.skysongdev.skysongitems.api.TraitDefinition;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the defaults and copying of {@link TraitDefinition}. */
class TraitDefinitionTest extends MockBukkitTest {

    @Test
    void unsetFieldsHaveDefaults() {
        TraitDefinition definition = TraitDefinition.base("bearer");

        assertEquals(TraitDefinition.Kind.BASE, definition.kind());
        assertEquals("bearer", definition.name());
        assertEquals("", definition.description());
        assertEquals("Other", definition.category());
        assertEquals(Material.PAPER, definition.icon());
        assertEquals(0, definition.weight());
        assertNull(definition.template());
        assertEquals(List.of(), definition.valueTags());
        assertFalse(definition.isHidden());
        assertEquals("", definition.listEntry());
    }

    @Test
    void valueTagsAreCopied() {
        List<String> valueTags = new ArrayList<>(List.of("mana"));
        TraitDefinition definition = TraitDefinition.printable("mana_bar", "Mana: $1", valueTags);

        valueTags.add("max_mana");

        assertEquals(List.of("mana"), definition.valueTags());
    }

    @Test
    void anyKindCanReferenceTagsAndTheListIsCopied() {
        List<String> valueTags = new ArrayList<>(List.of("lethal_dice"));
        TraitDefinition definition = TraitDefinition.base("lethal").valueTags(valueTags);

        valueTags.add("deadly_dice");

        assertEquals(List.of("lethal_dice"), definition.valueTags());
    }

    @Test
    void aTraitListHasItsCategoriesAndPositionAndDrawsOneEntryPerLineAsAParagraphByDefault() {
        TraitDefinition definition = TraitDefinition.traitList("weapon_traits", List.of("Weapon"),
                ExtraLorePosition.below(LoreSection.SKILL));

        assertEquals(TraitDefinition.Kind.TRAIT_LIST, definition.kind());
        assertEquals(List.of("Weapon"), definition.categories());
        assertEquals(ExtraLorePosition.below(LoreSection.SKILL), definition.position());
        assertEquals("", definition.header());
        assertEquals("", definition.prefix());
        assertEquals(TraitDefinition.DEFAULT_ENTRY, definition.entry());
        assertFalse(definition.isInline());
        assertFalse(definition.isJoined());
        assertFalse(definition.isSameLine());
        assertEquals(TraitDefinition.DEFAULT_LIST_SEPARATOR, definition.listSeparator());
        assertTrue(definition.isHidden());
    }

    @Test
    void renameKeepsItsPrefixAsTheTemplate() {
        TraitDefinition definition = TraitDefinition.rename("cantrip", "[Cantrip]");

        assertEquals(TraitDefinition.Kind.RENAME, definition.kind());
        assertEquals("[Cantrip]", definition.template());
    }
}
