package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.breweries.Cauldron;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/**
 * TheBrewingProject's active cauldrons, which its public API doesn't offer: scoops take
 * brews out of them the way a glass bottle does.
 */
public interface BrewingCauldrons {
    /** The active TheBrewingProject cauldron at this block, or empty when there is none. */
    Optional<Scoopable> at(Block block);

    /** An active cauldron that brews can be taken out of. */
    interface Scoopable {
        /** The cauldron, as TheBrewingProject's events name it. */
        Cauldron cauldron();

        /** The brew in it, with its brewing time brought up to now. */
        Brew updatedBrew();

        /** Builds the item for this source and marks the brew as taken out, as a glass bottle does. */
        ItemStack extract(ItemSource source);

        /** Lowers the water one level, and removes the cauldron once it is empty. */
        void lowerLevel();
    }
}
