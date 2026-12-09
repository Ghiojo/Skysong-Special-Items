package org.skysongdev.skysongitems.apiimpl;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.api.ItemComponents;
import org.skysongdev.skysongitems.api.event.ItemChangeCause;
import org.skysongdev.skysongitems.components.ComponentEditor;
import org.skysongdev.skysongitems.components.ComponentYaml;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Reads an item's editable components, and changes them through the {@link ComponentEditor}. */
final class ItemComponentsImpl implements ItemComponents {
    private final ComponentEditor editor;
    private final ItemWrites.ItemCheck check;

    ItemComponentsImpl(ComponentEditor editor, ItemWrites.ItemCheck check) {
        this.editor = editor;
        this.check = check;
    }

    @Override
    public @NotNull List<String> ids() {
        return editor.components().ids();
    }

    @Override
    public @NotNull Optional<String> get(ItemStack item, @NotNull String componentId) {
        StoredValues.requireMainThread();
        String id = editor.component(componentId).name();
        return Optional.ofNullable(changed(item).get(id));
    }

    @Override
    public @NotNull Map<String, String> changed(ItemStack item) {
        StoredValues.requireMainThread();
        return item == null ? Map.of() : Map.copyOf(editor.changed(item));
    }

    @Override
    public void set(Player holder, @NotNull ItemStack item, @NotNull String componentId, @NotNull String value) {
        check.require(item);
        editorFor(holder).set(item, componentId, ComponentYaml.words(value));
    }

    @Override
    public void reset(Player holder, @NotNull ItemStack item, @NotNull String componentId) {
        check.require(item);
        editorFor(holder).reset(item, componentId);
    }

    @Override
    public void remove(Player holder, @NotNull ItemStack item, @NotNull String componentId) {
        check.require(item);
        editorFor(holder).remove(item, componentId);
    }

    @Override
    public @NotNull List<String> entries(ItemStack item, @NotNull String componentId) {
        StoredValues.requireMainThread();
        return item == null ? List.of() : List.copyOf(editor.entries(componentId).entries(item));
    }

    @Override
    public void addEntry(Player holder, @NotNull ItemStack item, @NotNull String componentId, @NotNull String entry) {
        check.require(item);
        editorFor(holder).addEntry(item, componentId, ComponentYaml.words(entry));
    }

    @Override
    public void removeEntry(Player holder, @NotNull ItemStack item, @NotNull String componentId, int number) {
        check.require(item);
        editorFor(holder).removeEntry(item, componentId, number);
    }

    private ComponentEditor editorFor(Player holder) {
        return editor.editedBy(holder, ItemChangeCause.API);
    }
}
