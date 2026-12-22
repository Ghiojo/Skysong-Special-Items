package org.skysongdev.skysongitems.commands.brewing;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongitems.brewing.CleanBrewResults;
import org.skysongdev.skysongitems.messages.MessageFile;
import org.skysongdev.skysongitems.utils.Constants;

import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * {@code /si brewing}: settings for Skysong items that TheBrewingProject brews, saved to
 * {@code config.yml}.
 *
 * <ul>
 *     <li>{@code /si brewing meta}: lists the results that come out clean</li>
 *     <li>{@code /si brewing meta <id>}: tells whether that result comes out clean</li>
 *     <li>{@code /si brewing meta <id> <keep | clean>}: a result keeps TheBrewingProject's
 *         name, lore, quality and brew data, or comes out as a clean copy of its template</li>
 * </ul>
 */
public class BrewingCommand implements TabExecutor {
    private static final String META = "meta";
    private static final String KEEP = "keep";
    private static final String CLEAN = "clean";

    private final Supplier<CleanBrewResults> results;
    private final BiPredicate<String, Boolean> save;
    private final Supplier<List<String>> templateIds;

    public BrewingCommand() {
        this(() -> getPlugin().getCleanBrewResults(), (id, clean) -> getPlugin().setCleanBrewResult(id, clean),
                BrewingCommand::knownTemplateIds);
    }

    /**
     * @param results     the clean results, looked up on each use since {@code /si reload} replaces them
     * @param save        marks a result clean or not and saves, telling whether that changed anything
     * @param templateIds the ids a recipe can name as {@code skysong:<id>}, for tab completion
     */
    public BrewingCommand(Supplier<CleanBrewResults> results, BiPredicate<String, Boolean> save,
                          Supplier<List<String>> templateIds) {
        this.results = results;
        this.save = save;
        this.templateIds = templateIds;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || !META.equalsIgnoreCase(args[0]) || args.length > 3) {
            messages().send(sender, "brewing-usage");
        } else if (args.length == 1) {
            list(sender);
        } else if (args.length == 2) {
            messages().send(sender, results.get().isClean(args[1]) ? "brewing-meta-is-clean" : "brewing-meta-is-kept",
                    Placeholder.unparsed("id", args[1]));
        } else {
            set(sender, args[1], args[2].toLowerCase(Locale.ROOT));
        }
        return true;
    }

    private void list(CommandSender sender) {
        List<String> clean = results.get().all();
        if (clean.isEmpty()) {
            messages().send(sender, "brewing-meta-none");
        } else {
            messages().send(sender, "brewing-meta-list", Placeholder.unparsed("ids", String.join(", ", clean)));
        }
    }

    private void set(CommandSender sender, String id, String choice) {
        if (!KEEP.equals(choice) && !CLEAN.equals(choice)) {
            messages().send(sender, "brewing-usage");
            return;
        }
        boolean clean = CLEAN.equals(choice);
        boolean changed = save.test(id, clean);
        String key = clean ? "brewing-meta-now-clean" : "brewing-meta-now-kept";
        messages().send(sender, changed ? key : "brewing-meta-unchanged", Placeholder.unparsed("id", id),
                Placeholder.unparsed("choice", choice));
    }

    private static MessageFile messages() {
        return getPlugin().getMessages();
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options(args).stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }

    private List<String> options(String[] args) {
        if (args.length == 1) {
            return List.of(META);
        }
        if (!META.equalsIgnoreCase(args[0])) {
            return List.of();
        }
        return switch (args.length) {
            case 2 -> Stream.concat(results.get().all().stream(), templateIds.get().stream()).distinct().sorted().toList();
            case 3 -> List.of(KEEP, CLEAN);
            default -> List.of();
        };
    }

    /** The files in {@code brewing/} and the saved items, by id. */
    private static List<String> knownTemplateIds() {
        String[] files = getPlugin().getDataFolder().toPath().resolve("brewing").toFile().list();
        Stream<String> brewing = files == null ? Stream.empty()
                : Stream.of(files).filter(name -> name.endsWith(".yml")).map(name -> name.substring(0, name.length() - 4));
        return Stream.concat(brewing, Constants.itemFileNames.stream()).toList();
    }
}
