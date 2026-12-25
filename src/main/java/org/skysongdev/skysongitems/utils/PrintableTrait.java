package org.skysongdev.skysongitems.utils;

import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.api.ExtraLorePosition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * A trait that prints one line of lore, {@code type: printable} in config.yml, with
 * {@code $1}, {@code $2}... standing for the item's values of its value tags. The line goes
 * {@link ExtraLorePosition#afterLore() after the lore} unless its {@link #getPlacement()
 * placement} says otherwise, and printable traits next to each other share one paragraph.
 * An array tag's values are printed as its {@link #getArrays() arrays} key says.
 */
public class PrintableTrait extends Trait {
    protected String printable;
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$[1-9]");
    private TraitListTrait.Placement placement;
    private ArrayLore arrays = ArrayLore.DEFAULT;

    public PrintableTrait(String id, String type, String item, String name, String description, String printable, ArrayList<String> valuetags, int weight) {
        super(id, type, item, name, description);
        this.printable = printable;
        setValueTags(valuetags);
        this.placement = new TraitListTrait.Placement(ExtraLorePosition.afterLore(), LoreSpacing.PARAGRAPH, null, weight);
    }

    /** The line with each {@code $1}, {@code $2}... filled in, an array's values joined. */
    public String getParsedPrinting(ItemStack item) {
        TraitListTrait.TagValueReader values = values(item);
        return filled(printable, tagId -> values.read(tagId).flatMap(arrays::text));
    }

    /**
     * The lines this trait prints on the item: one, or for an array tag shown as entries one
     * per value, or shown as a sub-list the line without the array and a sub-line per value.
     * When an array tag it prints holds no values, it prints nothing.
     */
    public List<String> printedLines(ItemStack item) {
        TraitListTrait.TagValueReader values = values(item);
        Optional<Map<Integer, List<String>>> printedArrays = printedArrays(values);
        if (printedArrays.isEmpty()) {
            return List.of();
        }
        TextReader joined = tagId -> values.read(tagId).flatMap(arrays::text);
        if (printedArrays.get().isEmpty() || ArrayLore.Mode.JOINED.equals(arrays.mode())) {
            return List.of(filled(printable, joined));
        }
        return spreadLines(printedArrays.get().entrySet().iterator().next(), joined);
    }

    /**
     * The values of each array tag the line names, by value tag index from 0; empty when
     * one of them holds no values on the item.
     */
    private Optional<Map<Integer, List<String>>> printedArrays(TraitListTrait.TagValueReader values) {
        Map<Integer, List<String>> printedArrays = new LinkedHashMap<>();
        for (int index : referencedIndexes()) {
            Optional<List<String>> elements = arrayElements(index, values);
            if (elements.isPresent() && elements.get().isEmpty()) {
                return Optional.empty();
            }
            elements.ifPresent(list -> printedArrays.put(index, list));
        }
        return Optional.of(printedArrays);
    }

    /** The lines that lay out this array's values as entries or a sub-list. */
    private List<String> spreadLines(Map.Entry<Integer, List<String>> spread, TextReader joined) {
        String spreadTag = getValueTags().get(spread.getKey());
        if (ArrayLore.Mode.ENTRIES.equals(arrays.mode())) {
            return spread.getValue().stream().map(element -> filled(printable,
                    tagId -> spreadTag.equals(tagId) ? Optional.of(element) : joined.read(tagId))).toList();
        }
        List<String> lines = new ArrayList<>();
        lines.add(filled(withoutPlaceholder(spread.getKey()), joined));
        spread.getValue().stream().map(arrays::subentryFor).forEach(lines::add);
        return lines;
    }

    /** The text the item's value of one tag stands for. */
    @FunctionalInterface
    private interface TextReader {
        Optional<String> read(String tagId);
    }

    private static TraitListTrait.TagValueReader values(ItemStack item) {
        return TraitListTrait.TagValueReader.of(item.getPersistentDataContainer(), getPlugin().getTagRegistry());
    }

    /** The value tag indexes the line names, from 0, in the order of the value tags. */
    private List<Integer> referencedIndexes() {
        List<Integer> indexes = new ArrayList<>();
        for (int index = 0; index < getValueTags().size() && index < 9; index++) {
            if (printable.contains("$" + (index + 1))) {
                indexes.add(index);
            }
        }
        return indexes;
    }

    /** The values of this value tag when it is an array tag, none when the item lacks it; empty otherwise. */
    private Optional<List<String>> arrayElements(int index, TraitListTrait.TagValueReader values) {
        TagRegistry.RegisteredTag tag = getPlugin().getTagRegistry().find(getValueTags().get(index));
        if (tag == null || !TagTypes.isArray(tag.type())) {
            return Optional.empty();
        }
        return Optional.of(values.read(getValueTags().get(index)).filter(List.class::isInstance)
                .map(value -> ArrayLore.elements((List<?>) value)).orElse(List.of()));
    }

    /** The line without this value tag's placeholder and the spaces before it. */
    private String withoutPlaceholder(int index) {
        return printable.replaceAll("\\s*\\$" + (index + 1), "");
    }

    /** The text with every placeholder of a value tag the item has a value for filled in. */
    private String filled(String text, TextReader values) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder result = new StringBuilder();
        List<String> valueTags = getValueTags();
        while (matcher.find()) {
            int index = Integer.parseInt(matcher.group().substring(1)) - 1;
            Optional<String> value = index < valueTags.size() ? values.read(valueTags.get(index)) : Optional.empty();
            matcher.appendReplacement(result, Matcher.quoteReplacement(value.orElse(matcher.group())));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /** How the values of array tags are printed. */
    public ArrayLore getArrays() {
        return arrays;
    }

    public void setArrays(ArrayLore arrays) {
        this.arrays = Objects.requireNonNull(arrays, "arrays");
    }

    public int getWeight(){
        return placement.weight();
    }

    /** Where the line goes, how it meets what is next to it, and its weight among the lines there. */
    public TraitListTrait.Placement getPlacement() {
        return placement;
    }

    public void setPlacement(TraitListTrait.Placement placement) {
        this.placement = Objects.requireNonNull(placement, "placement");
    }

    @Override
    public String getType(){
        return "printable";
    }
}
