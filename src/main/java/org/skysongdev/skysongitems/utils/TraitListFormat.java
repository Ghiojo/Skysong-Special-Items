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
 *
 * @param header    the first text of the list, or empty for none
 * @param prefix    what goes before every entry, or empty for nothing
 * @param entry     the text of each listed trait without a list entry of its own
 * @param inline    whether the entries share lines rather than taking one each
 * @param separator what goes between entries that share a line
 */
public record TraitListFormat(String header, String prefix, String entry, boolean inline, String separator) {
    public static final String DEFAULT_ENTRY = "$name";
    public static final String DEFAULT_SEPARATOR = ", ";
    private static final Pattern REFERENCE = Pattern.compile("\\s*\\$ref([1-9])");
    private static final Pattern GROUP = Pattern.compile("\\{([^{}]*\\$ref[1-9][^{}]*)}");

    public TraitListFormat {
        header = Objects.requireNonNullElse(header, "");
        prefix = Objects.requireNonNullElse(prefix, "");
        entry = Objects.requireNonNullElse(entry, DEFAULT_ENTRY);
        separator = Objects.requireNonNullElse(separator, DEFAULT_SEPARATOR);
    }

    /** This trait's entry, with its name, description and the item's values filled in. */
    String entryFor(Trait trait, TraitListTrait.TagValueReader values) {
        String template = trait.getListEntry().isBlank() ? entry : trait.getListEntry();
        String text = template.replace("$name", Objects.requireNonNullElse(trait.getName(), trait.getId()))
                .replace("$description", Objects.requireNonNullElse(trait.getDescription(), ""));
        return prefix + fillReferences(fillGroups(text, trait, values), trait, values);
    }

    /** Each braced group with its references filled in, or left out when one has no value. */
    private static String fillGroups(String text, Trait trait, TraitListTrait.TagValueReader values) {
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

    private static boolean hasEveryValue(String text, Trait trait, TraitListTrait.TagValueReader values) {
        Matcher matcher = REFERENCE.matcher(text);
        while (matcher.find()) {
            if (referencedValue(trait, Integer.parseInt(matcher.group(1)) - 1, values).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The references filled in; one without a value is left out with the spaces before it. */
    private static String fillReferences(String text, Trait trait, TraitListTrait.TagValueReader values) {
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
