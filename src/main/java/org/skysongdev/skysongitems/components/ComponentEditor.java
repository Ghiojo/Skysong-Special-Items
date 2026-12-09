package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Sets, resets and removes the editable vanilla components of an item, the one write path for
 * {@code /si component} and the API. A component an item has changed from its material's
 * default is either set to a value or removed.
 */
public final class ComponentEditor {
    /** What {@link #changed} shows for a component taken off an item. */
    public static final String REMOVED = "removed";

    private final EditableComponents components;
    private final BiConsumer<ItemStack, DataComponentType> resetter;

    public ComponentEditor(EditableComponents components) {
        this(components, ItemStack::resetData);
    }

    /** @param resetter puts a component back to the material's default; replaceable for tests */
    ComponentEditor(EditableComponents components, BiConsumer<ItemStack, DataComponentType> resetter) {
        this.components = components;
        this.resetter = resetter;
    }

    public EditableComponents components() {
        return components;
    }

    /**
     * Sets a component to the typed value, replacing any value it had.
     *
     * @param words the value as staff type it, one word per element
     * @return a note for staff about anything else the change did, empty when there is none
     * @throws InvalidComponentValue when there is no such component or the value isn't one of its values
     */
    public Optional<String> set(ItemStack item, String componentId, List<String> words) {
        return component(componentId).set(item, words);
    }

    /**
     * Puts a component back to the material's default.
     *
     * @throws InvalidComponentValue when there is no such component
     */
    public void reset(ItemStack item, String componentId) {
        resetter.accept(item, component(componentId).type());
    }

    /**
     * Takes a component off the item, including one its material has by default.
     *
     * @throws InvalidComponentValue when there is no such component
     */
    public void remove(ItemStack item, String componentId) {
        item.unsetData(component(componentId).type());
    }

    /**
     * Every editable component the item has changed from its material's default, by id, with
     * its value as staff would type it, or {@value #REMOVED}.
     */
    public Map<String, String> changed(ItemStack item) {
        Map<String, String> changed = new LinkedHashMap<>();
        for (EditableComponent<?> component : components.all()) {
            if (item.isDataOverridden(component.type())) {
                changed.put(component.name(), component.describeOn(item).orElse(REMOVED));
            }
        }
        return changed;
    }

    /** What {@link #changed} shows, kept so that {@link #apply} can put it on another item. */
    public SavedComponents saved(ItemStack item) {
        Map<String, String> values = new LinkedHashMap<>();
        Map<String, List<String>> entries = new LinkedHashMap<>();
        List<String> removed = new ArrayList<>();
        changed(item).forEach((id, value) -> {
            if (REMOVED.equals(value)) {
                removed.add(id);
                return;
            }
            values.put(id, value);
            if (component(id) instanceof ComponentEntries list && !list.entries(item).isEmpty()) {
                entries.put(id, list.entries(item));
            }
        });
        return new SavedComponents(values, entries, removed);
    }

    /**
     * Puts saved components on an item: the values first, then their entries, then the
     * removals. A value or entry that isn't one any more, such as a saved item edited by hand,
     * is skipped with a warning and the rest still applied.
     *
     * @param warnings told about each part that was skipped and why
     */
    public void apply(ItemStack item, SavedComponents saved, Consumer<String> warnings) {
        saved.values().forEach((id, value) -> tryTo(warnings, id, () -> setWithoutEntries(item, id, value)));
        saved.entries().forEach((id, list) -> list.forEach(entry ->
                tryTo(warnings, id, () -> entries(id).addEntry(item, ComponentYaml.words(entry)))));
        saved.removed().forEach(id -> tryTo(warnings, id, () -> remove(item, id)));
    }

    /** Sets a saved value; its entries are added after, so any the item already had are cleared. */
    private void setWithoutEntries(ItemStack item, String componentId, String value) {
        set(item, componentId, ComponentYaml.words(value));
        if (component(componentId) instanceof ComponentEntries list) {
            list.clearEntries(item);
        }
    }

    private static void tryTo(Consumer<String> warnings, String componentId, Runnable edit) {
        try {
            edit.run();
        } catch (InvalidComponentValue e) {
            warnings.accept("Skipped the saved " + componentId + " component: " + e.getMessage());
        }
    }

    /**
     * The list part of the component with this id, such as a consumable's effects.
     *
     * @throws InvalidComponentValue when there is no such component, or it has no list part
     */
    public ComponentEntries entries(String componentId) {
        if (component(componentId) instanceof ComponentEntries entries) {
            return entries;
        }
        throw new InvalidComponentValue(componentId + " has no entries; only "
                + String.join(" and ", withEntries()) + " do.");
    }

    private List<String> withEntries() {
        return components.all().stream().filter(ComponentEntries.class::isInstance).map(EditableComponent::name).toList();
    }

    /**
     * The component with this id.
     *
     * @throws InvalidComponentValue when there is none
     */
    public EditableComponent<?> component(String componentId) {
        return components.find(componentId).orElseThrow(
                () -> new InvalidComponentValue("There is no editable component called " + componentId + "."));
    }
}
