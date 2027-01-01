package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Puts lore text on the end of the line before it, after a separator, wrapping at
 * {@link TextParser#MAX_CHARACTERS} letters between whole pieces, so no word or entry is
 * ever cut in two.
 */
final class SharedLine {
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final TextReplacementConfig TRAILING_SPACES = TextReplacementConfig.builder()
            .match(Pattern.compile("\\s+$")).replacement("").build();

    private SharedLine() {
    }

    /**
     * Adds these pieces to the last of these lines, the separator before the first, going
     * on to new lines when one would pass the limit, then adds the rest under them. With no
     * line to go on, or a blank one, the pieces start a line of their own with no separator.
     * A piece that starts a new line never has the separator before it.
     */
    static void append(List<Component> lines, Component separator, List<Component> units, List<Component> rest) {
        boolean continues = !lines.isEmpty() && !isBlank(lines.getLast());
        Component line = continues ? lines.removeLast() : Component.empty();
        int length = width(line);
        Component before = continues ? separator : Component.empty();
        for (Component unit : units) {
            Component trimmed = unit.replaceText(TRAILING_SPACES);
            if (length > 0 && length + width(before) + width(trimmed) > TextParser.MAX_CHARACTERS) {
                lines.add(line);
                line = Component.empty();
                length = 0;
                before = Component.empty();
            }
            line = Component.empty().append(line).append(before).append(trimmed);
            length += width(before) + width(trimmed);
            String text = PLAIN.serialize(unit);
            before = Component.text(text.substring(text.stripTrailing().length()), lastStyle(unit));
        }
        lines.add(line);
        lines.addAll(rest);
    }

    /** The words of this line, each with the space after it and the style it shows in. */
    static List<Component> words(Component line) {
        List<Component> runs = new ArrayList<>();
        flatten(line, Style.empty(), runs);
        List<Component> words = new ArrayList<>();
        List<Component> word = new ArrayList<>();
        for (Component run : runs) {
            if (!(run instanceof TextComponent text)) {
                word.add(run);
                continue;
            }
            for (String token : text.content().split("(?<= )")) {
                word.add(Component.text(token, run.style()));
                if (token.endsWith(" ")) {
                    words.add(Component.empty().children(word));
                    word = new ArrayList<>();
                }
            }
        }
        if (!word.isEmpty()) {
            words.add(Component.empty().children(word));
        }
        return words;
    }

    /** This component and its children as pieces with no children, each in its full style. */
    private static void flatten(Component component, Style inherited, List<Component> runs) {
        Style style = component.style().merge(inherited, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        if (component instanceof TextComponent text) {
            if (!text.content().isEmpty()) {
                runs.add(Component.text(text.content(), style));
            }
        } else {
            runs.add(component.children(List.of()).style(style));
        }
        for (Component child : component.children()) {
            flatten(child, style, runs);
        }
    }

    /** The style the last piece of this word shows in, so the space after it goes on in it. */
    private static Style lastStyle(Component unit) {
        List<Component> pieces = unit.children();
        return pieces.isEmpty() ? unit.style() : pieces.getLast().style();
    }

    private static int width(Component component) {
        return PLAIN.serialize(component).length();
    }

    private static boolean isBlank(Component line) {
        return PLAIN.serialize(line).isEmpty();
    }
}
