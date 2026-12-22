package org.skysongdev.skysongitems.apiimpl;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.api.BrewingScoops;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.io.File;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link BrewingScoops}, the API form of {@code /si scoop}. */
class BrewingScoopsApiTest extends MockBukkitTest {
    @Test
    void putSavesTheScoopAndASecondScoopDecidesWhoTakesTheRecipeOut() {
        SkysongItems plugin = loadTestPlugin();
        BrewingScoops scoops = SkysongItemsApi.get().brewing();
        BrewScoop hand = new BrewScoop("hand", BrewScoop.HAND, Set.of("animal_glue"), null, null);

        scoops.put(hand);

        assertEquals(List.of(hand), scoops.forRecipe("animal_glue"));
        assertFalse(scoops.bottleAllowed("animal_glue"));
        assertTrue(scoops.bottleAllowed("mead"));
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "config.yml"));
        assertEquals("hand", saved.getString("brewing.scoops.hand.item"));
    }

    @Test
    void removeTakesTheScoopOutOfTheConfigAndAReloadKeepsItOut() {
        SkysongItems plugin = loadTestPlugin();
        BrewingScoops scoops = SkysongItemsApi.get().brewing();
        scoops.put(new BrewScoop("hand", BrewScoop.HAND, Set.of("animal_glue"), null, null));

        assertTrue(scoops.remove("hand"));
        plugin.reloadConfig();
        plugin.reloadScoops();

        assertTrue(scoops.all().isEmpty());
        assertFalse(scoops.remove("hand"));
    }
}
