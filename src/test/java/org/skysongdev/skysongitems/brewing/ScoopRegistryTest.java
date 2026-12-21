package org.skysongdev.skysongitems.brewing;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.testsupport.RecordedLogs;

import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reads, writes and applies the scoops under {@code brewing.scoops} in config.yml. */
class ScoopRegistryTest extends MockBukkitTest {
    private static final String CONFIG = """
            brewing:
              scoops:
                default:
                  recipes: [herbal_tonic]
                hand:
                  item: hand
                  recipes: [animal_glue]
                  permission: skysong.scoop.hand
                ladle:
                  item: skysong:ladle
                  recipes: [animal_glue, herbal_tonic, stew]
                  wear: { uses: charges, cost: 2, consume_when_empty: true }
                bowl:
                  item: minecraft:bowl
                  recipes: []
                broken:
                  item: minecraft:not_a_material
            """;

    private final ScoopRegistry registry = new ScoopRegistry();
    private final RecordedLogs logs = new RecordedLogs();

    @BeforeEach
    void loadConfig() throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(CONFIG);
        registry.load(config, recording());
    }

    private Logger recording() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(logs);
        return logger;
    }

    @Test
    void loadReadsEveryScoopAndSkipsOnesThatCantBeRead() {
        assertEquals(List.of("bowl", "default", "hand", "ladle"), registry.all().stream().map(BrewScoop::name).toList());
        assertEquals(new BrewScoop("ladle", "skysong:ladle", Set.of("animal_glue", "herbal_tonic", "stew"), null,
                new BrewScoop.Wear(BrewScoop.Meter.CHARGES, 2, true)), registry.get("ladle").orElseThrow());
        assertEquals("skysong.scoop.hand", registry.get("hand").orElseThrow().permission());
        assertEquals(1, logs.records().size());
        assertTrue(logs.records().get(0).getMessage().contains("broken"));
    }

    @Test
    void listedRecipesComeOutOnlyWithTheirScoopsAndTheBottleWhenDefaultListsThem() {
        assertEquals(List.of("hand", "ladle"), registry.forRecipe("animal_glue").stream().map(BrewScoop::name).toList());
        assertFalse(registry.bottleAllowed("animal_glue"));
        assertTrue(registry.bottleAllowed("herbal_tonic"));
        assertTrue(registry.bottleAllowed("mead"));
        assertFalse(registry.isScooped("mead"));
    }

    @Test
    void putAndRemoveWriteTheConfigSoItReadsBackTheSame() {
        YamlConfiguration config = new YamlConfiguration();
        BrewScoop spoon = new BrewScoop("spoon", "minecraft:stick", Set.of("stew"), "skysong.spoon",
                new BrewScoop.Wear(BrewScoop.Meter.HP, 1, false));
        registry.put(spoon, config);
        registry.put(registry.get("bowl").orElseThrow(), config);
        registry.remove("bowl", config);

        ScoopRegistry reread = new ScoopRegistry();
        reread.load(config, recording());

        assertEquals(List.of(spoon), reread.all());
    }
}
