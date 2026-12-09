package org.skysongdev.skysongitems.components;

import java.util.List;
import java.util.Map;

/**
 * The components a saved item gives every item made from it: each changed component's value
 * as staff would type it, the entries of components that have them, and the components taken
 * off. Read from an item with {@link ComponentEditor#saved} and put on one with
 * {@link ComponentEditor#apply}; written to and read from the saved item's YAML by
 * {@link ComponentYaml}.
 *
 * @param values  each set component's value, by id, in the form {@code /si component set} takes
 * @param entries each component's entries, by id, in the form {@code /si component entry add} takes
 * @param removed the ids of the components taken off
 */
public record SavedComponents(Map<String, String> values, Map<String, List<String>> entries, List<String> removed) {
    /** No components changed. */
    public static final SavedComponents NONE = new SavedComponents(Map.of(), Map.of(), List.of());

    public SavedComponents {
        values = Map.copyOf(values);
        entries = Map.copyOf(entries);
        removed = List.copyOf(removed);
    }

    public boolean isEmpty() {
        return values.isEmpty() && removed.isEmpty();
    }
}
