package org.skysongdev.skysongitems.components;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Writes saved components to a saved item's {@code components:} section and reads them back:
 *
 * <pre>{@code
 * components:
 *   max_stack_size: 16
 *   swing_animation: stab 8
 *   unbreakable: true
 *   use_effects: {can_sprint: true, speed: 0.5, vibrations: true}
 *   consumable:
 *     seconds: 0.8
 *     animation: drink
 *     effects: ["apply speed 30 1 chance=1"]
 *   removed: [food]
 * }</pre>
 *
 * A value typed as {@code key=value} words becomes a map, a single word a plain value, and any
 * other value the text {@code /si component set} takes. Entries are listed under the name the
 * component gives them, such as {@code effects}.
 */
public final class ComponentYaml {
    /** The section of a saved item that holds its components. */
    public static final String SECTION = "components";
    private static final String REMOVED = "removed";
    private static final Pattern WHOLE_NUMBER = Pattern.compile("-?\\d+");
    private static final Pattern DECIMAL = Pattern.compile("-?\\d+\\.\\d+");

    private ComponentYaml() {
    }

    /** The words of a value or entry as staff would type it. */
    public static List<String> words(String text) {
        return text.isBlank() ? List.of() : Arrays.asList(text.trim().split("\\s+"));
    }

    /** The saved components as the values of a {@code components:} section. */
    public static Map<String, Object> write(SavedComponents saved, EditableComponents components) {
        Map<String, Object> section = new LinkedHashMap<>();
        saved.values().forEach((id, value) -> section.put(id, toYaml(components, id, value, saved.entries().get(id))));
        if (!saved.removed().isEmpty()) {
            section.put(REMOVED, saved.removed());
        }
        return section;
    }

    private static Object toYaml(EditableComponents components, String id, String value, List<String> entries) {
        EditableComponent<?> component = components.find(id).orElse(null);
        if (component instanceof FlagComponent) {
            return Boolean.TRUE;
        }
        List<String> words = words(value);
        if (words.isEmpty() || words.stream().anyMatch(word -> word.indexOf('=') < 1)) {
            return words.size() == 1 ? scalar(words.get(0)) : value;
        }
        Map<String, Object> named = new LinkedHashMap<>();
        words.forEach(word -> named.put(word.substring(0, word.indexOf('=')), scalar(word.substring(word.indexOf('=') + 1))));
        if (entries != null && component instanceof ComponentEntries list) {
            named.put(list.entryListName(), entries);
        }
        return named;
    }

    /** A number or true/false as itself, so the YAML shows {@code 16} rather than {@code '16'}. */
    private static Object scalar(String word) {
        if (WHOLE_NUMBER.matcher(word).matches()) {
            try {
                return Integer.parseInt(word);
            } catch (NumberFormatException e) {
                return word;
            }
        }
        if (DECIMAL.matcher(word).matches()) {
            return Double.parseDouble(word);
        }
        if ("true".equals(word) || "false".equals(word)) {
            return Boolean.parseBoolean(word);
        }
        return word;
    }

    /** The components in a saved item's {@code components:} section; none when it has no section. */
    public static SavedComponents read(ConfigurationSection section, EditableComponents components) {
        if (section == null) {
            return SavedComponents.NONE;
        }
        Map<String, String> values = new LinkedHashMap<>();
        Map<String, List<String>> entries = new LinkedHashMap<>();
        for (String id : section.getKeys(false)) {
            if (!REMOVED.equals(id)) {
                readValue(section, id, components, values, entries);
            }
        }
        return new SavedComponents(values, entries, section.getStringList(REMOVED));
    }

    private static void readValue(ConfigurationSection section, String id, EditableComponents components,
                                  Map<String, String> values, Map<String, List<String>> entries) {
        EditableComponent<?> component = components.find(id).orElse(null);
        ConfigurationSection named = section.getConfigurationSection(id);
        if (named == null) {
            boolean flagOff = component instanceof FlagComponent && !section.getBoolean(id);
            if (!flagOff) {
                values.put(id, component instanceof FlagComponent ? FlagComponent.ON : String.valueOf(section.get(id)));
            }
            return;
        }
        String listName = component instanceof ComponentEntries list ? list.entryListName() : null;
        List<String> words = new ArrayList<>();
        for (String key : named.getKeys(false)) {
            if (key.equals(listName)) {
                entries.put(id, named.getStringList(key));
            } else {
                words.add(key + "=" + named.get(key));
            }
        }
        values.put(id, String.join(" ", words));
    }
}
