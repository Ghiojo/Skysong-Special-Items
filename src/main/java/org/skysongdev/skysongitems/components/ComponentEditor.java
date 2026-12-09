package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.api.event.ItemChangeCause;
import org.skysongdev.skysongitems.api.event.ItemComponentChangeEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Sets, resets and removes the editable vanilla components of an item, the one write path for
 * {@code /si component} and the API. A component an item has changed from its material's
 * default is either set to a value or removed.
 *
 * <p>Each write fires an {@link ItemComponentChangeEvent} for every component it changed, naming
 * the holder and cause {@link #editedBy} gives, unless the editor is {@link #silently() silent}.
 * Putting saved components on a new item with {@link #apply} fires none.
 */
public final class ComponentEditor {
    /** What {@link #changed} shows for a component taken off an item. */
    public static final String REMOVED = "removed";

    private final EditableComponents components;
    private final BiConsumer<ItemStack, DataComponentType> resetter;
    private final @Nullable Player holder;
    private final ItemChangeCause cause;
    private final boolean firesEvents;

    /** An editor whose changes fire their events as {@link ItemChangeCause#COMMAND} with no holder. */
    public ComponentEditor(EditableComponents components) {
        this(components, ItemStack::resetData);
    }

    /** @param resetter puts a component back to the material's default; replaceable for tests */
    ComponentEditor(EditableComponents components, BiConsumer<ItemStack, DataComponentType> resetter) {
        this(components, resetter, null, ItemChangeCause.COMMAND, true);
    }

    private ComponentEditor(EditableComponents components, BiConsumer<ItemStack, DataComponentType> resetter,
                            @Nullable Player holder, ItemChangeCause cause, boolean firesEvents) {
        this.components = components;
        this.resetter = resetter;
        this.holder = holder;
        this.cause = cause;
        this.firesEvents = firesEvents;
    }

    /**
     * An editor making the same changes, whose events name this holder and cause.
     *
     * @param holder the player holding the edited item, or null when unknown
     */
    public ComponentEditor editedBy(@Nullable Player holder, ItemChangeCause cause) {
        return new ComponentEditor(components, resetter, holder, cause, firesEvents);
    }

    /** An editor making the same changes without firing events, for items nobody holds. */
    public ComponentEditor silently() {
        return new ComponentEditor(components, resetter, holder, cause, false);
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
        EditableComponent<?> component = component(componentId);
        return tracked(item, () -> component.set(item, words));
    }

    /**
     * Puts a component back to the material's default.
     *
     * @throws InvalidComponentValue when there is no such component
     */
    public void reset(ItemStack item, String componentId) {
        DataComponentType type = component(componentId).type();
        tracked(item, () -> resetter.accept(item, type));
    }

    /**
     * Takes a component off the item, including one its material has by default.
     *
     * @throws InvalidComponentValue when there is no such component
     */
    public void remove(ItemStack item, String componentId) {
        DataComponentType type = component(componentId).type();
        tracked(item, () -> item.unsetData(type));
    }

    /**
     * Adds an entry at the end of a component's list, giving the item the component with its
     * defaults first when it has none.
     *
     * @param words the entry as staff type it, one word per element
     * @throws InvalidComponentValue when there is no such component, it has no list part, or the
     *                               entry isn't one
     */
    public void addEntry(ItemStack item, String componentId, List<String> words) {
        ComponentEntries list = entries(componentId);
        tracked(item, () -> list.addEntry(item, words));
    }

    /**
     * Removes an entry from a component's list.
     *
     * @param number the entry's number, counted from 1
     * @throws InvalidComponentValue when there is no such component or entry, or it has no list part
     */
    public void removeEntry(ItemStack item, String componentId, int number) {
        ComponentEntries list = entries(componentId);
        tracked(item, () -> list.removeEntry(item, number));
    }

    private void tracked(ItemStack item, Runnable edit) {
        tracked(item, () -> {
            edit.run();
            return null;
        });
    }

    /** Runs an edit and fires an event for every component it changed. */
    private <T> T tracked(ItemStack item, Supplier<T> edit) {
        if (!firesEvents) {
            return edit.get();
        }
        Map<String, ItemComponentChangeEvent.Value> before = values(item);
        T result = edit.get();
        Map<String, ItemComponentChangeEvent.Value> after = values(item);
        for (EditableComponent<?> component : components.all()) {
            ItemComponentChangeEvent.Value oldValue = before.get(component.name());
            ItemComponentChangeEvent.Value newValue = after.get(component.name());
            if (!Objects.equals(oldValue, newValue)) {
                new ItemComponentChangeEvent(holder, item, component.name(), oldValue, newValue, cause).callEvent();
            }
        }
        return result;
    }

    /** The changed components with their entries, as the change events carry them. */
    private Map<String, ItemComponentChangeEvent.Value> values(ItemStack item) {
        Map<String, ItemComponentChangeEvent.Value> values = new LinkedHashMap<>();
        changed(item).forEach((id, value) -> values.put(id, new ItemComponentChangeEvent.Value(value,
                component(id) instanceof ComponentEntries list ? list.entries(item) : List.of())));
        return values;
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
        saved.removed().forEach(id -> tryTo(warnings, id, () -> item.unsetData(component(id).type())));
    }

    /** Sets a saved value; its entries are added after, so any the item already had are cleared. */
    private void setWithoutEntries(ItemStack item, String componentId, String value) {
        component(componentId).set(item, ComponentYaml.words(value));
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
