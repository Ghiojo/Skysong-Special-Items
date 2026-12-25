package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import io.papermc.paper.persistence.PersistentDataContainerView;
import org.skysongdev.skysongitems.api.ExtraLorePosition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * A trait that lists the item's other traits of some categories in its lore, next to a
 * lore section and in that section's colour: {@code type: traitlist} in config.yml.
 * It is worked out each time the lore is drawn, so nothing about it is stored on items.
 */
public class TraitListTrait extends Trait {
    /** What a trait list shows and where: the parts of its config entry beyond a plain trait's. */
    public record Spec(List<String> categories, Placement placement, TraitListFormat format) {
        public Spec {
            categories = categories.stream().map(category -> category.toLowerCase(Locale.ROOT)).toList();
        }
    }

    /**
     * Where the list goes, how it meets its section or the list before it, what goes between
     * it and the text it shares a line with, and its weight among lists at one spot.
     */
    public record Placement(ExtraLorePosition position, LoreSpacing spacing, String listSeparator, int weight) {
        /** What goes between a list and the text it shares a line with, when not set. */
        public static final String DEFAULT_LIST_SEPARATOR = " | ";

        public Placement {
            listSeparator = Objects.requireNonNullElse(listSeparator, DEFAULT_LIST_SEPARATOR);
        }
    }

    /** A list drawn on an item: its lines, where they go and its weight there. */
    record Drawn(ExtraLorePosition position, int weight, LoreBlock block) {
    }

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final Spec spec;

    public TraitListTrait(String id, String type, String item, String name, String description, Spec spec) {
        super(id, type, item, name, description);
        this.spec = spec;
        setHidden(true);
    }

    public Spec getSpec() {
        return spec;
    }

    @Override
    public String getType() {
        return "traitlist";
    }

    /**
     * The traits this list shows on an item with these traits: the ones of its categories,
     * in config order, never a trait list.
     */
    public List<Trait> listed(List<String> itemTraitIds, TraitRegistry registry) {
        List<Trait> listed = new ArrayList<>();
        for (Trait trait : registry.getAll()) {
            if (!(trait instanceof TraitListTrait) && isListedCategory(trait) && hasTrait(itemTraitIds, trait)) {
                listed.add(trait);
            }
        }
        return listed;
    }

    private boolean isListedCategory(Trait trait) {
        return trait.getPropType() != null && spec.categories().contains(trait.getPropType().toLowerCase(Locale.ROOT));
    }

    private static boolean hasTrait(List<String> itemTraitIds, Trait trait) {
        return itemTraitIds.stream().anyMatch(id -> id.equalsIgnoreCase(trait.getId()));
    }

    /**
     * The text of each listed trait's entry on this item, placeholders filled in: one entry
     * per listed trait, or for an array shown as entries or a sub-list, one per line it takes.
     */
    public List<String> entries(List<String> itemTraitIds, TraitRegistry registry, TagValueReader values) {
        return listed(itemTraitIds, registry).stream().flatMap(trait -> spec.format().entriesFor(trait, values).stream()).toList();
    }

    /** This list as drawn on an item, or empty when the item has nothing for it to list. */
    Optional<Drawn> draw(List<String> itemTraitIds, TraitRegistry registry, TagValueReader values) {
        List<String> entries = entries(itemTraitIds, registry, values);
        if (entries.isEmpty()) {
            return Optional.empty();
        }
        String color = TextParser.colorOf(spec.placement().position());
        List<Component> lines = rendered(color, spec.format().lines(entries));
        Placement placement = spec.placement();
        return Optional.of(new Drawn(placement.position(), placement.weight(), block(color, entries, lines)));
    }

    /** The drawn lines as a block; a same-line one also gets the pieces of its shared line. */
    private LoreBlock block(String color, List<String> entries, List<Component> lines) {
        Placement placement = spec.placement();
        if (placement.spacing() != LoreSpacing.SAME_LINE) {
            return new LoreBlock(lines, placement.spacing() == LoreSpacing.JOINED);
        }
        TraitListFormat format = spec.format();
        return new LoreBlock(lines, LoreSpacing.SAME_LINE, rendered(color, placement.listSeparator()),
                rendered(color, format.sharedLinePieces(entries)), rendered(color, format.linesUnderSharedLine(entries)));
    }

    private static List<Component> rendered(String color, List<String> texts) {
        return texts.stream().map(text -> rendered(color, text)).toList();
    }

    private static Component rendered(String color, String text) {
        return MINI_MESSAGE.deserialize(color + text).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** The trait lists among these traits drawn on the item, heaviest first, then by id. */
    static List<Drawn> drawAll(List<String> itemTraitIds, TraitRegistry registry, TagValueReader values) {
        List<TraitListTrait> lists = new ArrayList<>();
        for (String id : itemTraitIds) {
            if (registry.get(id) instanceof TraitListTrait list) {
                lists.add(list);
            }
        }
        lists.sort(Comparator.comparingInt((TraitListTrait list) -> list.spec.placement().weight()).reversed()
                .thenComparing(Trait::getId));
        List<Drawn> drawn = new ArrayList<>();
        for (TraitListTrait list : lists) {
            list.draw(itemTraitIds, registry, values).ifPresent(drawn::add);
        }
        return drawn;
    }

    /** Reads an item's tag values, for {@code $ref} placeholders. */
    @FunctionalInterface
    public interface TagValueReader {
        /** The value of the tag on the item as stored, a list for an array tag, or empty when it has none. */
        Optional<Object> read(String tagId);

        /** Reads from this item data through the tags registered in this registry. */
        static TagValueReader of(PersistentDataContainerView data, TagRegistry tags) {
            return tagId -> {
                TagRegistry.RegisteredTag tag = tags.find(tagId);
                if (tag == null || tag.type() == null || !data.has(tag.key(), tag.type())) {
                    return Optional.empty();
                }
                return Optional.ofNullable(data.get(tag.key(), tag.type()));
            };
        }
    }
}
