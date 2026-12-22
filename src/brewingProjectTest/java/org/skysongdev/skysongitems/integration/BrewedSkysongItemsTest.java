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
 * Brew results built from a Skysong template keep what TheBrewingProject stamps on them,
 * unless they are listed in {@code brewing.clean_results}: those come out as a clean copy
 * of their template.
 */
class BrewedSkysongItemsTest extends MockBukkitTest {
    private static final NamespacedKey BREW_SCORE = new NamespacedKey("brewery", "score");

    private final TBPSkysongIntegration integration = new TBPSkysongIntegration();

    @BeforeEach
    void writeGlueTemplate() throws IOException {
        SkysongItems plugin = loadTestPlugin();
        BrewingTemplates.writeBrewing(plugin, "animal_glue", BrewingTemplates.skysongItem("Animal Glue", "animal_glue"));
        BrewingTemplates.writeBrewing(plugin, "healing_potion", BrewingTemplates.skysongItem("Healing Potion", "healing_potion"));
        plugin.setCleanBrewResult("skysong:animal_glue", true);
    }

    /** The result as TheBrewingProject hands it out: renamed, new lore, its own tags. */
    private ItemStack stampedResult(int amount) {
        return stampedResult("animal_glue", amount);
    }

    private ItemStack stampedResult(String id, int amount) {
        ItemStack result = integration.createItem(id).orElseThrow();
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
    void unlistedSkysongResultsKeepTheBrewingProjectsMeta() {
        ItemStack potion = stampedResult("healing_potion", 1);
        CauldronExtractEvent event = new CauldronExtractEvent(mock(Cauldron.class),
                new ItemSource.BrewBasedSource(mock(Brew.class), new Brew.State.Other()), new CancelState.Allowed(), null);
        event.setItemResult(potion);

        new SkysongItemReloader(integration).onCauldronExtract(event);

        ItemStack result = event.getItemResult().get();
        assertEquals(9.5, result.getPersistentDataContainer().get(BREW_SCORE, PersistentDataType.DOUBLE));
        assertEquals(Component.text("Animal Glue (brewed)"), result.getItemMeta().displayName());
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
