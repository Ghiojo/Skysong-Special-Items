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
 * In an entry {@code $name} and {@code $description} are the trait's, and {@code $ref1},
 * {@code $ref2}... the item's values of the trait's value tags; a {@code $ref} without a
 * value is left out together with the spaces before it.
 *
 * @param header    the first text of the list, or empty for none
 * @param entry     the text of each listed trait
 * @param inline    whether the entries share lines rather than taking one each
 * @param separator what goes between entries that share a line
 */
public record TraitListFormat(String header, String entry, boolean inline, String separator) {
    public static final String DEFAULT_ENTRY = "$name";
    public static final String DEFAULT_SEPARATOR = ", ";
    private static final Pattern REFERENCE = Pattern.compile("\\s*\\$ref([1-9])");

    public TraitListFormat {
        header = Objects.requireNonNullElse(header, "");
        entry = Objects.requireNonNullElse(entry, DEFAULT_ENTRY);
        separator = Objects.requireNonNullElse(separator, DEFAULT_SEPARATOR);
    }

    /** This trait's entry, with its name, description and the item's values filled in. */
    String entryFor(Trait trait, TraitListTrait.TagValueReader values) {
        String text = entry.replace("$name", Objects.requireNonNullElse(trait.getName(), trait.getId()))
                .replace("$description", Objects.requireNonNullElse(trait.getDescription(), ""));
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

    private static Optional<String> referencedValue(Trait trait, int index, TraitListTrait.TagValueReader values) {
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
        String line = header.isBlank() ? "" : header + " ";
        for (int index = 0; index < entries.size(); index++) {
            String piece = entries.get(index) + (index < entries.size() - 1 ? separator : "");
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

    private static int visibleLength(String text) {
        return TextParser.stripColor(text).length();
    }
}
