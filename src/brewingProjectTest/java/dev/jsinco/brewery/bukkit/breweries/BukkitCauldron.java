package dev.jsinco.brewery.bukkit.breweries;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.breweries.Cauldron;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import org.bukkit.inventory.ItemStack;

/**
 * Stands in for TheBrewingProject's own cauldron class, which it doesn't publish, with the
 * methods SkysongItems' scoops call by reflection, as TheBrewingProject 3.5.3 declares them.
 */
public abstract class BukkitCauldron implements Cauldron {
    public abstract Brew getUpdatedBrew();

    public abstract ItemStack extractBrew(ItemSource itemSource);

    public abstract boolean decrementLevel();
}
