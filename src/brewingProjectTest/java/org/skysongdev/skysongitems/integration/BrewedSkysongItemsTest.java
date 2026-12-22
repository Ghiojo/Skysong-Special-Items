package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.breweries.Cauldron;
import dev.jsinco.brewery.api.util.CancelState;
import dev.jsinco.brewery.bukkit.api.event.transaction.CauldronExtractEvent;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.brewing.BrewingTemplates;
import org.skysongdev.skysongitems.integration.listeners.SkysongItemReloader;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Brew results built from a Skysong template come out of TheBrewingProject as a clean
 * copy of that template, without what TheBrewingProject stamps on them.
 */
class BrewedSkysongItemsTest extends MockBukkitTest {
    private static final NamespacedKey BREW_SCORE = new NamespacedKey("brewery", "score");

    private final TBPSkysongIntegration integration = new TBPSkysongIntegration();

    @BeforeEach
    void writeGlueTemplate() throws IOException {
        SkysongItems plugin = loadTestPlugin();
        BrewingTemplates.writeBrewing(plugin, "animal_glue", BrewingTemplates.skysongItem("Animal Glue", "animal_glue"));
    }

    /** The result as TheBrewingProject hands it out: renamed, new lore, its own tags. */
    private ItemStack stampedResult(int amount) {
        ItemStack result = integration.createItem("animal_glue").orElseThrow();
        result.editMeta(meta -> {
            meta.displayName(Component.text("Animal Glue (brewed)"));
            meta.lore(List.of(Component.text("Quality: Excellent")));
            meta.getPersistentDataContainer().set(BREW_SCORE, PersistentDataType.DOUBLE, 9.5);
        });
        result.setAmount(amount);
        return result;
    }

    private ItemStack templateItem() {
        ItemStack template = integration.createItem("animal_glue").orElseThrow();
        template.editPersistentDataContainer(data -> data.remove(ItemKeys.BREWED_FROM));
        return template;
    }

    @Test
    void createdResultsAreMarkedWithTheirId() {
        ItemStack result = integration.createItem("animal_glue").orElseThrow();

        assertEquals("animal_glue", result.getPersistentDataContainer().get(ItemKeys.BREWED_FROM, PersistentDataType.STRING));
    }

    @Test
    void freshCopyIsTheTemplateItemWithTheResultsAmount() {
        ItemStack fresh = integration.freshCopy(stampedResult(3)).orElseThrow();

        assertTrue(fresh.isSimilar(templateItem()));
        assertEquals(3, fresh.getAmount());
    }

    @Test
    void freshCopyIsEmptyForAnUnmarkedItem() {
        assertTrue(integration.freshCopy(templateItem()).isEmpty());
    }

    @Test
    void cauldronResultsComeOutClean() {
        CauldronExtractEvent event = new CauldronExtractEvent(mock(Cauldron.class),
                new ItemSource.BrewBasedSource(mock(Brew.class), new Brew.State.Other()), new CancelState.Allowed(), null);
        event.setItemResult(stampedResult(1));

        new SkysongItemReloader(integration).onCauldronExtract(event);

        assertTrue(event.getItemResult().get().isSimilar(templateItem()));
    }

    @Test
    void otherResultsAreLeftAlone() {
        ItemStack potion = new ItemStack(Material.POTION);
        CauldronExtractEvent event = new CauldronExtractEvent(mock(Cauldron.class),
                new ItemSource.BrewBasedSource(mock(Brew.class), new Brew.State.Other()), new CancelState.Allowed(), null);
        event.setItemResult(potion);

        new SkysongItemReloader(integration).onCauldronExtract(event);

        assertEquals(potion, event.getItemResult().get());
    }
}
