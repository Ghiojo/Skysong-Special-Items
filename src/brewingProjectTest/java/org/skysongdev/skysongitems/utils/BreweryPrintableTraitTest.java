package org.skysongdev.skysongitems.utils;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.brew.BrewManager;
import dev.jsinco.brewery.api.brew.BrewScore;
import dev.jsinco.brewery.api.config.Configuration;
import dev.jsinco.brewery.api.integration.IntegrationManager;
import dev.jsinco.brewery.api.recipe.Recipe;
import dev.jsinco.brewery.api.recipe.RecipeRegistry;
import dev.jsinco.brewery.bukkit.api.TheBrewingProjectApi;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Checks that brew scores are read through TheBrewingProject's API. */
class BreweryPrintableTraitTest extends MockBukkitTest {
    @SuppressWarnings("unchecked")
    private final RecipeRegistry<ItemStack> recipes = mock(RecipeRegistry.class);
    private final Brew brew = mock(Brew.class);
    private BreweryPrintableTrait trait;
    private ItemStack bottle;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void loadPluginWithBrewingProject() {
        TheBrewingProjectApi api = mock(TheBrewingProjectApi.class);
        BrewManager<ItemStack> brews = mock(BrewManager.class);
        Configuration configuration = mock(Configuration.class);
        when(configuration.language()).thenReturn(Locale.ENGLISH);
        when(api.getConfiguration()).thenReturn(configuration);
        when(api.getIntegrationManager()).thenReturn(mock(IntegrationManager.class));
        when(api.getBrewManager()).thenReturn(brews);
        when(api.getRecipeRegistry()).thenReturn(recipes);
        server.getServicesManager().register(TheBrewingProjectApi.class, api,
                MockBukkit.createMockPlugin("TheBrewingProject"), ServicePriority.Normal);
        loadTestPlugin();
        trait = new BreweryPrintableTrait(
                "quality", "breweryprintable", "item", "Quality", "", "Quality: ;!", new ArrayList<>(), 0);
        bottle = new ItemStack(Material.POTION);
        when(brews.fromItem(bottle)).thenReturn(Optional.of(brew));
    }

    @Test
    void printsTheScoreOfTheClosestRecipe() {
        @SuppressWarnings("unchecked")
        Recipe<ItemStack> recipe = mock(Recipe.class);
        BrewScore score = mock(BrewScore.class);
        when(score.displayName()).thenReturn(Component.text("Excellent"));
        when(brew.closestRecipe(recipes)).thenReturn(Optional.of(recipe));
        when(brew.score(recipe)).thenReturn(score);

        Component printing = trait.getBrewedPrinting(bottle);

        assertEquals("Quality: Excellent!", PlainTextComponentSerializer.plainText().serialize(printing));
    }

    @Test
    void printsNothingWithoutAMatchingRecipe() {
        when(brew.closestRecipe(recipes)).thenReturn(Optional.empty());

        assertNull(trait.getBrewedPrinting(bottle));
    }
}
