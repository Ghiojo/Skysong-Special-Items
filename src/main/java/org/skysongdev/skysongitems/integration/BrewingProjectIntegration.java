package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.recipe.Recipe;
import dev.jsinco.brewery.bukkit.api.TheBrewingProjectApi;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.brewing.ScoopWear;
import org.skysongdev.skysongitems.integration.listeners.ScoopListener;
import org.skysongdev.skysongitems.integration.listeners.SkysongItemReloader;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Everything SkysongItems does with TheBrewingProject: registering Skysong items
 * as brewing ingredients, refreshing item lore when brews are taken out, taking
 * brews out with scoops, and exposing the API used to print brew scores.
 *
 * <p>This class references TheBrewingProject's classes, so only create it after
 * {@link SoftDependency#isInstalled} confirms the plugin is present.
 */
public final class BrewingProjectIntegration {
    private final TBPSkysongIntegration itemIntegration = new TBPSkysongIntegration();
    private TheBrewingProjectApi api;

    /** Registers Skysong items with TheBrewingProject. Call from {@code onLoad}. */
    public void registerItemIntegration() {
        itemIntegration.loadIfPossible();
    }

    /** Connects to TheBrewingProject's API and starts listening to its brewing events. */
    public void enable(SkysongItems plugin) {
        api = plugin.getServer().getServicesManager().load(TheBrewingProjectApi.class);
        plugin.getServer().getPluginManager().registerEvents(new SkysongItemReloader(itemIntegration), plugin);
        openCauldrons(api, plugin.getLogger()).ifPresent(cauldrons -> plugin.getServer().getPluginManager().registerEvents(
                new ScoopListener(cauldrons, api::getRecipeRegistry, plugin::getScoops,
                        new ScoopWear(plugin::getItemEditor), plugin::getMessages), plugin));
    }

    /**
     * TheBrewingProject's cauldrons, for scoops, or empty with one warning when this version
     * of TheBrewingProject doesn't have the methods scoops use: brews then come out with a
     * glass bottle only.
     */
    static Optional<BrewingCauldrons> openCauldrons(Object theBrewingProject, Logger logger) {
        if (theBrewingProject == null) {
            logger.warning("TheBrewingProject's API isn't registered, so scoops are off.");
            return Optional.empty();
        }
        try {
            return Optional.of(ReflectiveBrewingCauldrons.of(theBrewingProject));
        } catch (ReflectiveOperationException | ClassCastException e) {
            logger.warning("This version of TheBrewingProject doesn't have the cauldron methods scoops use, "
                    + "so scoops are off and brews come out with a glass bottle only: " + e);
            return Optional.empty();
        }
    }

    /**
     * Tells TheBrewingProject that Skysong items can now be created. Call once
     * tags and traits are loaded.
     */
    public void markItemsReady() {
        itemIntegration.registerComplete();
    }

    /** The names of TheBrewingProject's recipes, sorted, or none before it is enabled. */
    public List<String> recipeNames() {
        if (api == null) {
            return List.of();
        }
        return api.getRecipeRegistry().getRecipes().stream().map(Recipe::getRecipeName).sorted().toList();
    }

    public TheBrewingProjectApi getApi() {
        return api;
    }
}
