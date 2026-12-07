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

    /** Where the list goes, whether it joins its section, and its weight among lists at one spot. */
    public record Placement(ExtraLorePosition position, boolean joined, int weight) {
    }

    /** A list drawn on an item: its lines and where they go. */
    record Drawn(ExtraLorePosition position, LoreBlock block) {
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

    /** The text of each listed trait's entry on this item, placeholders filled in. */
    public List<String> entries(List<String> itemTraitIds, TraitRegistry registry, TagValueReader values) {
        return listed(itemTraitIds, registry).stream().map(trait -> spec.format().entryFor(trait, values)).toList();
    }

    /** This list as drawn on an item, or empty when the item has nothing for it to list. */
    Optional<Drawn> draw(List<String> itemTraitIds, TraitRegistry registry, TagValueReader values) {
        List<String> entries = entries(itemTraitIds, registry, values);
        if (entries.isEmpty()) {
            return Optional.empty();
        }
        String color = TextParser.colorOf(spec.placement().position());
        List<Component> lines = spec.format().lines(entries).stream()
                .map(line -> MINI_MESSAGE.deserialize(color + line)
                        .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE))
                .toList();
        return Optional.of(new Drawn(spec.placement().position(), new LoreBlock(lines, spec.placement().joined())));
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

    /** Reads an item's tag values as text, for {@code $ref} placeholders. */
    @FunctionalInterface
    public interface TagValueReader {
        /** The value of the tag on the item as text, or empty when it has none. */
        Optional<String> read(String tagId);

        /** Reads from this item data through the tags registered in this registry. */
        static TagValueReader of(PersistentDataContainerView data, TagRegistry tags) {
            return tagId -> {
                TagRegistry.RegisteredTag tag = tags.find(tagId);
                if (tag == null || tag.type() == null || !data.has(tag.key(), tag.type())) {
                    return Optional.empty();
                }
                return Optional.ofNullable(data.get(tag.key(), tag.type())).map(Object::toString);
            };
        }
    }
}
