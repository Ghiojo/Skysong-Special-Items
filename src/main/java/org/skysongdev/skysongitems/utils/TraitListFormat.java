package org.skysongdev.skysongitems.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How a trait list writes its traits: an optional header, then each trait's entry, either
 * one per line or joined on lines of at most {@link TextParser#MAX_CHARACTERS} letters.
 * A trait's own {@link Trait#getListEntry() list entry} is used in place of the list's
 * {@code entry} when it has one, and the {@code prefix} goes before every entry.
 * In an entry {@code $name} and {@code $description} are the trait's, and {@code $ref1},
 * {@code $ref2}... the item's values of the trait's value tags. Text in braces that holds a
 * {@code $ref} is left out whole when any of its {@code $ref}s has no value; any other
 * {@code $ref} without a value is left out together with the spaces before it.
 * An array tag's values are joined, or with {@link ArrayLore.Mode#ENTRIES entries} the trait
 * takes one entry per value, or with a {@link ArrayLore.Mode#SUBLIST sub-list} one entry
 * without the array and then a sub-line per value; inline, a sub-list takes entries. A
 * trait's own {@code listarrays} and {@code listsubentry} win over the list's.
 *
 * @param header    the first text of the list, or empty for none
 * @param prefix    what goes before every entry, or empty for nothing
 * @param entry     the text of each listed trait without a list entry of its own
 * @param inline    whether the entries share lines rather than taking one each
 * @param separator what goes between entries that share a line
 * @param arrays    how the values of array tags are shown
 */
public record TraitListFormat(String header, String prefix, String entry, boolean inline, String separator,
                              ArrayLore arrays) {
    public static final String DEFAULT_ENTRY = "$name";
    public static final String DEFAULT_SEPARATOR = ", ";
    private static final Pattern REFERENCE = Pattern.compile("\\s*\\$ref([1-9])");
    private static final Pattern GROUP = Pattern.compile("\\{([^{}]*\\$ref[1-9][^{}]*)}");

    public TraitListFormat {
        header = Objects.requireNonNullElse(header, "");
        prefix = Objects.requireNonNullElse(prefix, "");
        entry = Objects.requireNonNullElse(entry, DEFAULT_ENTRY);
        separator = Objects.requireNonNullElse(separator, DEFAULT_SEPARATOR);
        arrays = Objects.requireNonNullElse(arrays, ArrayLore.DEFAULT);
    }

    /** A format that joins the values of array tags. */
    public TraitListFormat(String header, String prefix, String entry, boolean inline, String separator) {
        this(header, prefix, entry, inline, separator, ArrayLore.DEFAULT);
    }

    /** The text the item's values of one tag stand for. */
    @FunctionalInterface
    private interface TextReader {
        Optional<String> read(String tagId);
    }

    /** This trait's entries: one, or one per value or line of the array it spreads. */
    List<String> entriesFor(Trait trait, TraitListTrait.TagValueReader values) {
        ArrayLore layout = arraysFor(trait);
        TextReader joined = tagId -> values.read(tagId).flatMap(layout::text);
        Optional<SpreadArray> spread = ArrayLore.Mode.JOINED.equals(layout.mode()) ? Optional.empty()
                : spreadArray(trait, values);
        if (spread.isEmpty()) {
            return List.of(entryFor(trait, joined));
        }
        String spreadTag = spread.get().tagId();
        List<String> elements = spread.get().elements();
        if (ArrayLore.Mode.ENTRIES.equals(layout.mode())) {
            return elements.stream().map(element -> entryFor(trait, tagId -> spreadTag.equals(tagId)
                    ? Optional.of(element) : joined.read(tagId))).toList();
        }
        List<String> lines = new ArrayList<>();
        lines.add(entryFor(trait, tagId -> spreadTag.equals(tagId) ? Optional.empty() : joined.read(tagId)));
        elements.stream().map(layout::subentryFor).forEach(lines::add);
        return lines;
    }

    /** How this trait shows arrays here: the list's way, with the trait's own choices on top. */
    private ArrayLore arraysFor(Trait trait) {
        ArrayLore layout = trait.getListArrays().map(arrays::withMode).orElse(arrays).withSubentry(trait.getListSubentry());
        return inline && ArrayLore.Mode.SUBLIST.equals(layout.mode()) ? layout.withMode(ArrayLore.Mode.ENTRIES) : layout;
    }

    /** An array tag and its values, laid out over several entries or lines. */
    private record SpreadArray(String tagId, List<String> elements) {
    }

    /** The first value tag the trait's entry names whose value on the item is an array with values. */
    private Optional<SpreadArray> spreadArray(Trait trait, TraitListTrait.TagValueReader values) {
        String template = templateFor(trait);
        List<String> valueTags = trait.getValueTags();
        for (int index = 0; index < valueTags.size() && index < 9; index++) {
            String tagId = valueTags.get(index);
            Optional<List<String>> elements = values.read(tagId).filter(List.class::isInstance)
                    .map(value -> ArrayLore.elements((List<?>) value)).filter(list -> !list.isEmpty());
            if (template.contains("$ref" + (index + 1)) && elements.isPresent()) {
                return Optional.of(new SpreadArray(tagId, elements.get()));
            }
        }
        return Optional.empty();
    }

    private String templateFor(Trait trait) {
        return trait.getListEntry().isBlank() ? entry : trait.getListEntry();
    }

    /** This trait's entry, with its name, description and the item's values filled in. */
    private String entryFor(Trait trait, TextReader values) {
        String text = templateFor(trait).replace("$name", Objects.requireNonNullElse(trait.getName(), trait.getId()))
                .replace("$description", Objects.requireNonNullElse(trait.getDescription(), ""));
        return prefix + fillReferences(fillGroups(text, trait, values), trait, values);
    }

    /** Each braced group with its references filled in, or left out when one has no value. */
    private static String fillGroups(String text, Trait trait, TextReader values) {
        Matcher matcher = GROUP.matcher(text);
        StringBuilder filled = new StringBuilder();
        while (matcher.find()) {
            String group = matcher.group(1);
            String replacement = hasEveryValue(group, trait, values) ? fillReferences(group, trait, values) : "";
            matcher.appendReplacement(filled, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(filled);
        return filled.toString();
    }

    private static boolean hasEveryValue(String text, Trait trait, TextReader values) {
        Matcher matcher = REFERENCE.matcher(text);
        while (matcher.find()) {
            if (referencedValue(trait, Integer.parseInt(matcher.group(1)) - 1, values).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The references filled in; one without a value is left out with the spaces before it. */
    private static String fillReferences(String text, Trait trait, TextReader values) {
        Matcher matcher = REFERENCE.matcher(text);
        StringBuilder filled = new StringBuilder();
        while (matcher.find()) {
            String spaces = matcher.group().substring(0, matcher.group().indexOf('$'));
            Optional<String> value = referencedValue(trait, Integer.parseInt(matcher.group(1)) - 1, values);
            matcher.appendReplacement(filled, Matcher.quoteReplacement(value.map(spaces::concat).orElse("")));
        }
        matcher.appendTail(filled);
        return filled.toString();
    }

    private static Optional<String> referencedValue(Trait trait, int index, TextReader values) {
        List<String> valueTags = trait.getValueTags();
        if (index >= valueTags.size()) {
            return Optional.empty();
        }
        return values.read(valueTags.get(index)).filter(value -> !value.isBlank());
    }

    /** The lines that show these entries, header first. */
    List<String> lines(List<String> entries) {
        if (!inline) {
            List<String> lines = new ArrayList<>();
            if (!header.isBlank()) {
                lines.add(header);
            }
            lines.addAll(entries);
            return lines;
        }
        return wrapped(entries);
    }

    /** The header and entries on shared lines, an entry never split across two. */
    private List<String> wrapped(List<String> entries) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String piece : pieces(entries)) {
            String longer = line + piece;
            if (!line.isBlank() && visibleLength(longer.stripTrailing()) > TextParser.MAX_CHARACTERS) {
                lines.add(line.stripTrailing());
                line = piece;
            } else {
                line = longer;
            }
        }
        lines.add(line.stripTrailing());
        return lines;
    }

    /**
     * What fills a line this list shares with the text before it, each piece kept whole:
     * inline, the header and each entry with the separator after it; otherwise the first line.
     */
    List<String> sharedLinePieces(List<String> entries) {
        if (!inline) {
            return lines(entries).subList(0, 1);
        }
        return pieces(entries);
    }

    /** The lines under the shared one: none inline, otherwise every line after the first. */
    List<String> linesUnderSharedLine(List<String> entries) {
        if (inline) {
            return List.of();
        }
        List<String> lines = lines(entries);
        return lines.subList(1, lines.size());
    }

    private List<String> pieces(List<String> entries) {
        List<String> pieces = new ArrayList<>();
        if (!header.isBlank()) {
            pieces.add(header + " ");
        }
        for (int index = 0; index < entries.size(); index++) {
            pieces.add(entries.get(index) + (index < entries.size() - 1 ? separator : ""));
        }
        return pieces;
    }

    private static int visibleLength(String text) {
        return TextParser.stripColor(text).length();
    }
}
