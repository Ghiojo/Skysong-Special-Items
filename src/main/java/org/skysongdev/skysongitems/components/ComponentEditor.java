package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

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
