package org.skysongdev.skysongitems.commands.components;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.api.event.ItemChangeCause;
import org.skysongdev.skysongitems.components.ComponentEditor;
import org.skysongdev.skysongitems.components.ComponentEntries;
import org.skysongdev.skysongitems.components.EditableComponent;
import org.skysongdev.skysongitems.components.InvalidComponentValue;
import org.skysongdev.skysongitems.utils.Constants;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si component} (alias {@code /si comp}): edits the vanilla components of the item in
 * the player's main hand.
 *
 * <ul>
 *     <li>{@code set <component> [value...]} sets a component, replacing any value it had</li>
 *     <li>{@code reset <component>} puts it back to the material's default</li>
 *     <li>{@code remove <component>} takes it off, even one the material has by default</li>
 *     <li>{@code view} lists the components the item has changed from its material's default</li>
 *     <li>{@code list} lists the components this command edits and what each takes</li>
 *     <li>{@code entry (add|remove|list) <component> ...} edits a component's list, such as a consumable's
 *     effects; see {@link ComponentEntryEdits}</li>
 * </ul>
 */
public class ComponentCommand implements TabExecutor {
    private static final String SET = "set";
    private static final String RESET = "reset";
    private static final String REMOVE = "remove";
    private static final String VIEW = "view";
    private static final String LIST = "list";
    private static final String ENTRY = "entry";
    private static final List<String> ACTIONS = List.of(SET, RESET, REMOVE, VIEW, LIST, ENTRY);
    private static final String USAGE = "Usage: /si component (set|reset|remove) (component) [value] | view | list"
            + " | entry (add|remove|list) (component) ...";

    private final Supplier<ComponentEditor> editor;

    public ComponentCommand() {
        this(() -> getPlugin().getComponentEditor());
    }

    /** @param editor the editor to use, looked up when the command runs */
    ComponentCommand(Supplier<ComponentEditor> editor) {
        this.editor = editor;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (LIST.equals(action)) {
            list(player);
        } else if (!ACTIONS.contains(action) || (!VIEW.equals(action) && args.length < 2)) {
            send(player, USAGE);
        } else if (item.getType().isAir()) {
            send(player, "<red>Hold the item you want to edit in your main hand.");
        } else {
            run(player, item, action, args);
        }
        return true;
    }

    private void run(Player player, ItemStack item, String action, String[] args) {
        if (VIEW.equals(action)) {
            view(player, item);
            return;
        }
        String componentId = args[1].toLowerCase(Locale.ROOT);
        ComponentEditor edits = editor.get().editedBy(player, ItemChangeCause.COMMAND);
        try {
            List<String> done = switch (action) {
                case SET -> set(edits, item, componentId, Arrays.asList(args).subList(2, args.length));
                case RESET -> List.of(reset(edits, item, componentId));
                case REMOVE -> List.of(remove(edits, item, componentId));
                default -> ComponentEntryEdits.run(edits, item, Arrays.copyOfRange(args, 1, args.length));
            };
            player.getInventory().setItemInMainHand(item);
            send(player, "<green>" + escape(done.get(0)));
            done.subList(1, done.size()).forEach(line -> player.sendMessage(MiniMessage.miniMessage()
                    .deserialize("<gray>" + escape(line))));
        } catch (InvalidComponentValue e) {
            send(player, "<red>" + escape(e.getMessage()));
        }
    }

    private static List<String> set(ComponentEditor edits, ItemStack item, String componentId, List<String> words) {
        Optional<String> note = edits.set(item, componentId, words);
        Optional<String> value = edits.component(componentId).describeOn(item);
        String done = componentId + " set" + value.filter(text -> !text.isEmpty()).map(text -> " to " + text).orElse("") + ".";
        return note.map(text -> List.of(done, text)).orElse(List.of(done));
    }

    private static String reset(ComponentEditor edits, ItemStack item, String componentId) {
        edits.reset(item, componentId);
        return componentId + " is back to the material's default.";
    }

    private static String remove(ComponentEditor edits, ItemStack item, String componentId) {
        edits.remove(item, componentId);
        return componentId + " removed from the item.";
    }

    private void view(Player player, ItemStack item) {
        Map<String, String> changed = editor.get().changed(item);
        if (changed.isEmpty()) {
            send(player, "This item uses its material's default components.");
            return;
        }
        send(player, "Components changed on this item:");
        changed.forEach((id, value) -> {
            player.sendMessage(MiniMessage.miniMessage().deserialize("<gray> - <gold>" + id + "<gray>: " + escape(value)));
            if (editor.get().component(id) instanceof ComponentEntries entries) {
                showEntries(player, entries.entries(item));
            }
        });
    }

    private static void showEntries(Player player, List<String> entries) {
        for (int i = 0; i < entries.size(); i++) {
            player.sendMessage(MiniMessage.miniMessage().deserialize("<gray>     " + (i + 1) + ". " + escape(entries.get(i))));
        }
    }

    private void list(CommandSender sender) {
        send(sender, "Editable components:");
        for (EditableComponent<?> component : editor.get().components().all()) {
            String usage = component.usage().isEmpty() ? "no value" : component.usage();
            sender.sendMessage(MiniMessage.miniMessage().deserialize("<gray> - <gold>" + component.name() + "<gray>: " + escape(usage)));
        }
    }

    private static String escape(String text) {
        return MiniMessage.miniMessage().escapeTags(text);
    }

    private static void send(CommandSender sender, String message) {
        sender.sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + message));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                                      @NotNull String[] args) {
        if (args.length == 1) {
            return startingWith(ACTIONS, args[0]);
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if (ENTRY.equals(action)) {
            return startingWith(ComponentEntryEdits.complete(editor.get(), Arrays.copyOfRange(args, 1, args.length)),
                    args[args.length - 1]);
        }
        if (VIEW.equals(action) || LIST.equals(action) || !ACTIONS.contains(action)) {
            return List.of();
        }
        if (args.length == 2) {
            return startingWith(editor.get().components().ids(), args[1]);
        }
        if (!SET.equals(action)) {
            return List.of();
        }
        List<String> typed = Arrays.asList(args).subList(2, args.length);
        return editor.get().components().find(args[1])
                .map(component -> startingWith(component.suggestions(typed), args[args.length - 1]))
                .orElse(List.of());
    }

    private static List<String> startingWith(List<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(lower)).toList();
    }
}
