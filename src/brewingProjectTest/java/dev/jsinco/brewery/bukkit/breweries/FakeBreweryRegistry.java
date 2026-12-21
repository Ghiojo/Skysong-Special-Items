package dev.jsinco.brewery.bukkit.breweries;

import dev.jsinco.brewery.api.structure.SinglePositionStructure;
import dev.jsinco.brewery.api.vector.BreweryLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Stands in for TheBrewingProject's BreweryRegistry: the active cauldrons by location. */
public final class FakeBreweryRegistry {
    private final Map<BreweryLocation, SinglePositionStructure> active = new HashMap<>();

    /** Makes the structure the active one at its location. */
    public void add(BreweryLocation position, SinglePositionStructure structure) {
        active.put(position, structure);
    }

    public Optional<SinglePositionStructure> getActiveSinglePositionStructure(BreweryLocation position) {
        return Optional.ofNullable(active.get(position));
    }
}
