package org.skysongdev.skysongitems.commands.components;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.components.ComponentEditor;
import org.skysongdev.skysongitems.components.ComponentEntries;
import org.skysongdev.skysongitems.components.EditableComponent;
import org.skysongdev.skysongitems.components.InvalidComponentValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * {@code /si component entry (add|remove|list) <component> ...}: edits the list part of a
 * component one entry at a time, such as a consumable's effects or a tool's rules.
 */
final class ComponentEntryEdits {
    static final String USAGE = "Usage: /si component entry (add|remove|list) (component) [entry | number]";
    private static final String ADD = "add";
    private static final String REMOVE = "remove";
    private static final String LIST = "list";
    static final List<String> ACTIONS = List.of(ADD, REMOVE, LIST);

    private ComponentEntryEdits() {
    }

    /**
     * Runs the edit and returns the messages to show the player.
     *
     * @param args the words after {@code entry}
     * @throws InvalidComponentValue when the component, entry or number isn't one
     */
    static List<ComponentMessage> run(ComponentEditor editor, ItemStack item, String[] args) {
        String action = args.length < 2 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (!ACTIONS.contains(action)) {
            throw new InvalidComponentValue(USAGE);
        }
        String componentId = args[1].toLowerCase(Locale.ROOT);
        ComponentEntries entries = editor.entries(componentId);
        List<String> rest = Arrays.asList(args).subList(2, args.length);
        return switch (action) {
            case ADD -> {
                editor.addEntry(item, componentId, rest);
                yield List.of(ComponentMessage.of("component-entry-added", ComponentMessage.component(componentId),
                        Placeholder.unparsed("entry", entries.entries(item).getLast())));
            }
            case REMOVE -> {
                editor.removeEntry(item, componentId, number(rest));
                yield List.of(ComponentMessage.of("component-entry-removed", ComponentMessage.component(componentId),
                        Placeholder.unparsed("number", rest.get(0))));
            }
            default -> numbered(componentId, entries.entries(item));
        };
    }

    private static int number(List<String> words) {
        try {
            return Integer.parseInt(words.size() == 1 ? words.get(0) : "");
        } catch (NumberFormatException e) {
            throw new InvalidComponentValue("Type the number of the entry to remove, as entry list shows it.");
        }
    }

    /** The entries numbered from 1, under a heading, or a line saying there are none. */
    static List<ComponentMessage> numbered(String componentId, List<String> entries) {
        if (entries.isEmpty()) {
            return List.of(ComponentMessage.of("component-entries-none", ComponentMessage.component(componentId)));
        }
        List<ComponentMessage> lines = new ArrayList<>();
        lines.add(ComponentMessage.of("component-entries", ComponentMessage.component(componentId)));
        for (int i = 0; i < entries.size(); i++) {
            lines.add(ComponentMessage.of("component-entries-entry", Placeholder.unparsed("number", String.valueOf(i + 1)),
                    Placeholder.unparsed("entry", entries.get(i))));
        }
        return lines;
    }

    /** Tab completions for the words after {@code entry}. */
    static List<String> complete(ComponentEditor editor, String[] args) {
        if (args.length == 1) {
            return ACTIONS;
        }
        if (args.length == 2) {
            return editor.components().all().stream().filter(ComponentEntries.class::isInstance)
                    .map(EditableComponent::name).toList();
        }
        List<String> typed = Arrays.asList(args).subList(2, args.length);
        return editor.components().find(args[1])
                .filter(component -> ADD.equalsIgnoreCase(args[0]) && component instanceof ComponentEntries)
                .map(component -> ((ComponentEntries) component).entrySuggestions(typed))
                .orElse(List.of());
    }
}
