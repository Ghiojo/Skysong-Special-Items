package dev.jsinco.brewery.bukkit.breweries;

/** Stands in for TheBrewingProject's plugin object, which hands out its brewery registry. */
public final class FakeBrewingProject {
    private final FakeBreweryRegistry registry = new FakeBreweryRegistry();

    public FakeBreweryRegistry getBreweryRegistry() {
        return registry;
    }
}
