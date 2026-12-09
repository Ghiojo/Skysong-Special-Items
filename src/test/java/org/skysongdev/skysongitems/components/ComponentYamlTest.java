package org.skysongdev.skysongitems.components;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Tests how saved components look in a saved item's YAML, and that they read back the same. */
class ComponentYamlTest extends MockBukkitTest {
    private final EditableComponents components = EditableComponents.builtIn();
    private final SavedComponents saved = new SavedComponents(
            Map.of("max_stack_size", "16",
                    "swing_animation", "stab 8",
                    "unbreakable", "on",
                    "consumable", "seconds=0.8 animation=drink sound=minecraft:entity.generic.eat particles=true"),
            Map.of("consumable", List.of("apply speed 30 1 chance=1")),
            List.of("food"));

    private YamlConfiguration written() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.createSection(ComponentYaml.SECTION, ComponentYaml.write(saved, components));
        return yaml;
    }

    @Test
    void valuesAreWrittenAsNumbersTextFlagsAndMaps() {
        YamlConfiguration yaml = written();

        assertEquals(16, yaml.get("components.max_stack_size"));
        assertEquals("stab 8", yaml.get("components.swing_animation"));
        assertEquals(true, yaml.get("components.unbreakable"));
        assertEquals(0.8, yaml.get("components.consumable.seconds"));
        assertEquals("drink", yaml.get("components.consumable.animation"));
        assertEquals(List.of("apply speed 30 1 chance=1"), yaml.getStringList("components.consumable.effects"));
        assertEquals(List.of("food"), yaml.getStringList("components.removed"));
    }

    @Test
    void writtenComponentsReadBackTheSame() throws InvalidConfigurationException {
        YamlConfiguration reloaded = new YamlConfiguration();
        reloaded.loadFromString(written().saveToString());

        assertEquals(saved, ComponentYaml.read(reloaded.getConfigurationSection("components"), components));
    }

    @Test
    void aSavedItemWithoutTheSectionHasNoComponents() {
        assertSame(SavedComponents.NONE, ComponentYaml.read(null, components));
    }

    @Test
    void aFlagSetToFalseIsLeftOut() throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("components:\n  glider: false\n  rarity: epic\n");

        assertEquals(Map.of("rarity", "epic"), ComponentYaml.read(yaml.getConfigurationSection("components"), components).values());
    }
}
