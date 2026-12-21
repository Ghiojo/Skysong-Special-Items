package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.vector.BreweryLocation;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import dev.jsinco.brewery.bukkit.breweries.BukkitCauldron;
import dev.jsinco.brewery.bukkit.breweries.FakeBrewingProject;
import dev.jsinco.brewery.bukkit.listener.ListenerUtil;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.testsupport.RecordedLogs;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Reaches cauldrons through TheBrewingProject's own methods, here stand-ins with the names
 * and signatures TheBrewingProject 3.5.3 has.
 */
class ReflectiveBrewingCauldronsTest extends MockBukkitTest {
    private final BukkitCauldron cauldron = mock(BukkitCauldron.class);
    private Block block;
    private BrewingCauldrons cauldrons;

    @BeforeEach
    void placeCauldron() {
        block = server.addSimpleWorld("world").getBlockAt(1, 64, 2);
        FakeBrewingProject brewingProject = new FakeBrewingProject();
        brewingProject.getBreweryRegistry().add(
                new BreweryLocation(1, 64, 2, block.getWorld().getUID()), cauldron);
        cauldrons = BrewingProjectIntegration.openCauldrons(brewingProject, Logger.getAnonymousLogger()).orElseThrow();
    }

    @AfterEach
    void forgetRemovedCauldrons() {
        ListenerUtil.clear();
    }

    @Test
    void theCauldronAtTheBlockIsFoundAndOnlyThere() {
        Brew brew = mock(Brew.class);
        ItemStack result = new ItemStack(Material.SLIME_BALL);
        ItemSource source = new ItemSource.ItemBasedSource(result);
        when(cauldron.getUpdatedBrew()).thenReturn(brew);
        when(cauldron.extractBrew(source)).thenReturn(result);

        BrewingCauldrons.Scoopable found = cauldrons.at(block).orElseThrow();

        assertSame(cauldron, found.cauldron());
        assertSame(brew, found.updatedBrew());
        assertSame(result, found.extract(source));
        assertTrue(cauldrons.at(block.getRelative(0, 1, 0)).isEmpty());
    }

    @Test
    void aCauldronIsRemovedOnlyOnceItsWaterRunsOut() {
        BrewingCauldrons.Scoopable found = cauldrons.at(block).orElseThrow();
        when(cauldron.decrementLevel()).thenReturn(false, true);

        found.lowerLevel();
        assertTrue(ListenerUtil.removed().isEmpty());
        found.lowerLevel();

        assertEquals(List.of(cauldron), ListenerUtil.removed());
    }

    @Test
    void aBrewingProjectWithoutTheseMethodsTurnsScoopsOffWithOneWarning() {
        RecordedLogs logs = new RecordedLogs();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(logs);

        assertTrue(BrewingProjectIntegration.openCauldrons(new Object(), logger).isEmpty());
        assertEquals(1, logs.records().size());
        assertTrue(logs.records().get(0).getMessage().contains("scoops are off"));
    }
}
