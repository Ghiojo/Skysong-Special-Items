package org.skysongdev.skysongitems.commands.brewing;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.brewing.ScoopItems;
import org.skysongdev.skysongitems.brewing.ScoopRegistry;
import org.skysongdev.skysongitems.integration.BrewingProjectIntegration;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemFactory;
import org.skysongdev.skysongitems.utils.ItemKeys;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si scoop}: sets the scoops that take brews out of TheBrewingProject cauldrons,
 * saved to {@code config.yml}.
 *
 * <ul>
 *     <li>{@code /si scoop list}</li>
 *     <li>{@code /si scoop add <name> <hand | held | minecraft:<material> | skysong:<material_id>>};
 *         {@code /si scoop add default} adds the glass bottle</li>
 *     <li>{@code /si scoop remove <name>}</li>
 *     <li>{@code /si scoop recipe <name> <add | remove> <recipe>}</li>
 *     <li>{@code /si scoop permission <name> <permission | none>}</li>
 *     <li>{@code /si scoop wear <name> <hp | charges> <cost> [consume]} or {@code /si scoop wear <name> none}</li>
 * </ul>
 */
public class ScoopCommand implements TabExecutor {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");
    private static final String NONE = "none";
    private static final String HELD = "held";
    private static final String USAGE = "Usage: /si scoop <list | add | remove | recipe | permission | wear>";
    private static final List<String> ACTIONS = List.of("list", "add", "remove", "recipe", "permission", "wear");

    private final Supplier<ScoopRegistry> scoops;
    private final Consumer<BrewScoop> save;
    private final Predicate<String> delete;
    private final Supplier<List<String>> recipeNames;

    public ScoopCommand() {
        this(() -> getPlugin().getScoops(), scoop -> getPlugin().putScoop(scoop), name -> getPlugin().removeScoop(name),
                () -> getPlugin().getBrewingProject().map(BrewingProjectIntegration::recipeNames).orElse(List.of()));
    }

    /**
     * @param scoops      the scoops, looked up on each use since {@code /si reload} replaces them
     * @param save        adds or replaces a scoop and saves it
     * @param delete      removes a scoop by name and saves, telling whether there was one
     * @param recipeNames TheBrewingProject's recipes, for tab completion
     */
    public ScoopCommand(Supplier<ScoopRegistry> scoops, Consumer<BrewScoop> save, Predicate<String> delete,
                        Supplier<List<String>> recipeNames) {
        this.scoops = scoops;
        this.save = save;
        this.delete = delete;
        this.recipeNames = recipeNames;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "list" -> list(sender);
            case "add" -> add(sender, args);
            case "remove" -> remove(sender, args);
            case "recipe" -> recipe(sender, args);
            case "permission" -> permission(sender, args);
            case "wear" -> wear(sender, args);
            default -> send(sender, USAGE);
        }
        return true;
    }

    private void list(CommandSender sender) {
        List<BrewScoop> all = scoops.get().all();
        if (all.isEmpty()) {
            send(sender, "There are no scoops, so every brew comes out with a glass bottle.");
            return;
        }
        send(sender, "Scoops:");
        for (BrewScoop scoop : all) {
            String recipes = scoop.recipes().isEmpty() ? "nothing" : String.join(", ", scoop.recipes().stream().sorted().toList());
            send(sender, "<gold>" + scoop.name() + "<gray> (" + scoop.item() + "): " + recipes
                    + (scoop.permission() == null ? "" : ", needs " + scoop.permission())
                    + (scoop.wear() == null ? "" : ", wears " + describe(scoop.wear())));
        }
    }

    private static String describe(BrewScoop.Wear wear) {
        return wear.cost() + " " + wear.uses().name().toLowerCase(Locale.ROOT)
                + (wear.consumeWhenEmpty() ? ", used up at 0" : "");
    }

    // MiniMessage would read <name> and the like as tags, so their brackets are escaped.
    private void add(CommandSender sender, String[] args) {
        String name = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (!NAME.matcher(name).matches()) {
            send(sender, "<red>Usage: /si scoop add \\<name> \\<hand | held | minecraft:\\<material> | skysong:\\<material_id>>");
            return;
        }
        Optional<String> item = BrewScoop.DEFAULT.equals(name) ? Optional.of("minecraft:glass_bottle")
                : scoopItem(sender, args.length < 3 ? "" : args[2]);
        if (item.isEmpty()) {
            return;
        }
        Optional<BrewScoop> existing = scoops.get().get(name);
        BrewScoop scoop = existing
                .map(old -> new BrewScoop(name, item.get(), old.recipes(), old.permission(), old.wear()))
                .orElseGet(() -> new BrewScoop(name, item.get(), Set.of(), null, null));
        save.accept(scoop);
        send(sender, "<green>Scoop " + name + (existing.isPresent() ? " changed" : " added") + " (" + scoop.item() + ")."
                + (scoop.recipes().isEmpty() ? " Add recipes with /si scoop recipe " + name + " add \\<recipe>." : ""));
    }

    /** The scoop item typed, with {@value #HELD} standing for the item in the player's main hand. */
    private static Optional<String> scoopItem(CommandSender sender, String typed) {
        if (HELD.equalsIgnoreCase(typed)) {
            return heldItem(sender);
        }
        String item = typed.toLowerCase(Locale.ROOT);
        try {
            ScoopItems.requireValid(item);
        } catch (IllegalArgumentException e) {
            send(sender, "<red>Give the scoop's item: hand, held, minecraft:\\<material> or skysong:\\<material_id>.");
            return Optional.empty();
        }
        return Optional.of(item.contains(":") || BrewScoop.HAND.equals(item) ? item : "minecraft:" + item);
    }

    private static Optional<String> heldItem(CommandSender sender) {
        if (!(sender instanceof Player player) || player.getInventory().getItemInMainHand().isEmpty()) {
            send(sender, "<red>Hold the scoop's item in your main hand to use held.");
            return Optional.empty();
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!ItemFactory.isSkysongItem(held)) {
            return Optional.of("minecraft:" + held.getType().getKey().getKey());
        }
        String materialId = held.getPersistentDataContainer().get(ItemKeys.MATERIAL_ID, PersistentDataType.STRING);
        if (materialId == null) {
            send(sender, "<red>This SkysongItems item has no material_id, so it can't be a scoop.");
            return Optional.empty();
        }
        return Optional.of("skysong:" + materialId);
    }

    private void remove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            send(sender, "<red>Usage: /si scoop remove \\<name>");
            return;
        }
        String name = args[1].toLowerCase(Locale.ROOT);
        if (delete.test(name)) {
            send(sender, "<green>Scoop " + name + " removed.");
        } else {
            send(sender, "<red>There is no scoop called " + name + ".");
        }
    }

    private void recipe(CommandSender sender, String[] args) {
        String change = args.length < 4 ? "" : args[2].toLowerCase(Locale.ROOT);
        if (!"add".equals(change) && !"remove".equals(change)) {
            send(sender, "<red>Usage: /si scoop recipe \\<name> \\<add | remove> \\<recipe>");
            return;
        }
        named(sender, args[1]).ifPresent(old -> {
            Set<String> recipes = new HashSet<>(old.recipes());
            boolean changed = "add".equals(change) ? recipes.add(args[3]) : recipes.remove(args[3]);
            save.accept(new BrewScoop(old.name(), old.item(), recipes, old.permission(), old.wear()));
            send(sender, (changed ? "<green>Scoop " + old.name() + " now takes out "
                    : "<yellow>Nothing changed: scoop " + old.name() + " takes out ") + listed(recipes) + ".");
        });
    }

    private static String listed(Set<String> recipes) {
        return recipes.isEmpty() ? "nothing" : String.join(", ", recipes.stream().sorted().toList());
    }

    private void permission(CommandSender sender, String[] args) {
        if (args.length < 3) {
            send(sender, "<red>Usage: /si scoop permission \\<name> \\<permission | none>");
            return;
        }
        named(sender, args[1]).ifPresent(old -> {
            String permission = NONE.equalsIgnoreCase(args[2]) ? null : args[2];
            save.accept(new BrewScoop(old.name(), old.item(), old.recipes(), permission, old.wear()));
            send(sender, permission == null ? "<green>Anyone may use scoop " + old.name() + "."
                    : "<green>Scoop " + old.name() + " now needs " + permission + ".");
        });
    }

    private void wear(CommandSender sender, String[] args) {
        Optional<BrewScoop> scoop = args.length < 3 ? Optional.empty() : named(sender, args[1]);
        if (scoop.isEmpty()) {
            if (args.length < 3) {
                send(sender, "<red>Usage: /si scoop wear \\<name> \\<hp | charges> \\<cost> [consume] or /si scoop wear \\<name> none");
            }
            return;
        }
        BrewScoop old = scoop.get();
        Optional<BrewScoop.Wear> wear = NONE.equalsIgnoreCase(args[2]) ? Optional.empty() : readWear(sender, args);
        if (wear.isEmpty() && !NONE.equalsIgnoreCase(args[2])) {
            return;
        }
        save.accept(new BrewScoop(old.name(), old.item(), old.recipes(), old.permission(), wear.orElse(null)));
        send(sender, wear.map(value -> "<green>Scoop " + old.name() + " now wears " + describe(value) + " each use.")
                .orElse("<green>Scoop " + old.name() + " no longer wears down."));
    }

    private static Optional<BrewScoop.Wear> readWear(CommandSender sender, String[] args) {
        try {
            BrewScoop.Meter meter = BrewScoop.Meter.valueOf(args[2].toUpperCase(Locale.ROOT));
            int cost = args.length < 4 ? 1 : Integer.parseInt(args[3]);
            boolean consume = args.length >= 5 && "consume".equalsIgnoreCase(args[4]);
            return Optional.of(new BrewScoop.Wear(meter, cost, consume));
        } catch (IllegalArgumentException e) {
            send(sender, "<red>Give hp or charges, then a cost of at least 1, then consume to use the scoop up at 0.");
            return Optional.empty();
        }
    }

    private Optional<BrewScoop> named(CommandSender sender, String typed) {
        String name = typed.toLowerCase(Locale.ROOT);
        Optional<BrewScoop> scoop = scoops.get().get(name);
        if (scoop.isEmpty()) {
            send(sender, "<red>There is no scoop called " + name + ". Add it with /si scoop add " + name + ".");
        }
        return scoop;
    }

    private static void send(CommandSender sender, String message) {
        sender.sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + message));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options(args[0].toLowerCase(Locale.ROOT), args.length).stream()
                .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }

    /** What may be typed as the argument at this position, counted from 1, after this action. */
    private List<String> options(String action, int position) {
        return switch (position) {
            case 1 -> ACTIONS;
            case 2 -> names(action);
            case 3 -> thirdArgument(action);
            default -> lastArgument(action, position);
        };
    }

    private List<String> lastArgument(String action, int position) {
        if (position == 4 && "recipe".equals(action)) {
            return recipeNames.get();
        }
        return position == 5 && "wear".equals(action) ? List.of("consume") : List.of();
    }

    private List<String> names(String action) {
        if ("list".equals(action)) {
            return List.of();
        }
        Stream<String> names = scoops.get().all().stream().map(BrewScoop::name);
        return "add".equals(action) ? Stream.concat(Stream.of(BrewScoop.DEFAULT), names).distinct().toList() : names.toList();
    }

    private static List<String> thirdArgument(String action) {
        return switch (action) {
            case "add" -> List.of(BrewScoop.HAND, HELD, "minecraft:bowl", "skysong:");
            case "recipe" -> List.of("add", "remove");
            case "permission" -> List.of(NONE);
            case "wear" -> List.of("hp", "charges", NONE);
            default -> List.of();
        };
    }
}
