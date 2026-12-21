package org.skysongdev.skysongitems.commands.transform;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.commands.timer.LaterEdits;
import org.skysongdev.skysongitems.commands.timer.TimingArgs;
import org.skysongdev.skysongitems.timer.TimerAction;
import org.skysongdev.skysongitems.timer.action.TransformTimerAction;
import org.skysongdev.skysongitems.transform.ItemTransformer;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.transform.Transformation;
import org.skysongdev.skysongitems.transform.TransformationRules;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si transform}: lets staff see the transformations loaded from transformations.yml.
 *
 * <ul>
 *     <li>{@code /si transform list} lists every rule, then every rule skipped on load and why</li>
 *     <li>{@code /si transform check} shows the held item's form and what it would become,
 *     without changing it</li>
 *     <li>{@code /si transform after <time>} transforms the held item once the time has passed,
 *     and {@code /si transform every <time>} each time it passes</li>
 * </ul>
 */
public class TransformationsCommand implements TabExecutor {
    private static final String USAGE = "Usage: /si transform <list | check | after <time> | every <time>>";

    private final Supplier<TransformationRules> rules;

    public TransformationsCommand() {
        this(() -> getPlugin().getTransformations());
    }

    /** @param rules looked up on each use, since /si reload replaces them */
    public TransformationsCommand(Supplier<TransformationRules> rules) {
        this.rules = rules;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "list" -> list(sender, rules.get());
            case "check" -> check(sender, rules.get());
            case "after", "every" -> schedule(sender, args);
            default -> getPlugin().getMessages().send(sender, "transformations-usage");
        }
        return true;
    }

    private static void list(CommandSender sender, TransformationRules rules) {
        List<Transformation> all = rules.all();
        if (all.isEmpty()) {
            getPlugin().getMessages().send(sender, "transformations-none");
        } else {
            getPlugin().getMessages().send(sender, "transformations-transformations",
                    Placeholder.parsed("size", String.valueOf(all.size())));
        }
        for (Transformation rule : all) {
            getPlugin().getMessages().send(sender, "transformations-list-entry",
                    Placeholder.parsed("from_id", String.valueOf(rule.fromId())),
                    Placeholder.parsed("target_material_id", String.valueOf(rule.targetMaterialId())),
                    Placeholder.parsed("target_id", String.valueOf(rule.targetId())));
        }
        for (String problem : rules.problems()) {
            getPlugin().getMessages().send(sender, "transformations-problem",
                    Placeholder.parsed("problem", String.valueOf(problem)));
        }
    }

    private static void check(CommandSender sender, TransformationRules rules) {
        if (!(sender instanceof Player player)) {
            getPlugin().getMessages().send(sender, "transformations-only-players-can-check-item");
            return;
        }
        String materialId = ItemTransformer.materialIdOf(player.getInventory().getItemInMainHand());
        if (materialId == null) {
            getPlugin().getMessages().send(player, "transformations-item-has-no-material-id");
            return;
        }
        Optional<Transformation> rule = rules.find(materialId);
        if (rule.isEmpty()) {
            getPlugin().getMessages().send(player, "transformations-item-form-which-has-no",
                    Placeholder.parsed("material_id", String.valueOf(materialId)));
            return;
        }
        getPlugin().getMessages().send(player, "transformations-item-form-and-transforms-into",
                Placeholder.parsed("material_id", String.valueOf(materialId)),
                Placeholder.parsed("target_material_id", String.valueOf(rule.get().targetMaterialId())),
                Placeholder.parsed("target_id", String.valueOf(rule.get().targetId())));
    }

    /** Stores a timer on the held item that transforms it later, or again and again. */
    private static void schedule(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            getPlugin().getMessages().send(sender, "transformations-only-players-can-time-item");
            return;
        }
        TimingArgs timing = TimingArgs.readOrRefuse(player, args, 0, true);
        if (timing == null) {
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        TimerAction transform = getPlugin().getTimerActions().find(TransformTimerAction.ID).orElseThrow();
        if (held.getType().isAir()
                || !ItemEditor.Result.DONE.equals(LaterEdits.schedule(player, held, timing, transform, null, null))) {
            getPlugin().getMessages().send(player, "transformations-item-has-no-transformation-time");
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 2) {
            return TimingArgs.suggestions(args, 0);
        }
        if (args.length != 1) {
            return List.of();
        }
        return List.of("list", "check", "after", "every").stream().filter(option -> option.startsWith(args[0])).toList();
    }
}
