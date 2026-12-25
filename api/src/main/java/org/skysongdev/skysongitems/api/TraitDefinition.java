package org.skysongdev.skysongitems.api;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A trait another plugin registers through {@link org.skysongdev.skysongitems.api.event.SkysongItemsRegisterEvent},
 * built like the three trait kinds in SkysongItems' config.yml:
 * <ul>
 *     <li>{@link #base(String)}: a plain trait, shown in {@code /si trait view} and on the item's details;</li>
 *     <li>{@link #printable(String, String, List)}: also prints a lore line, where {@code $1}, {@code $2}...
 *     are replaced by the values of the listed tags;</li>
 *     <li>{@link #rename(String, String)}: also adds a text in front of the item's name;</li>
 *     <li>{@link #traitList(String, List, ExtraLorePosition)}: lists the item's other traits of some
 *     categories in its lore, next to a lore section and in its colour, like {@code type: traitlist}.</li>
 * </ul>
 * Any kind can also reference tags with {@link #valueTags(List)}: a trait list prints their
 * values next to the trait's name, even when the trait prints nothing by itself.
 * The setters return this definition so they can be chained. SkysongItems copies the values
 * when the trait is registered, so changing a definition afterwards has no effect.
 */
public final class TraitDefinition {
    /** The kinds of trait, matching the {@code type} values in config.yml. */
    public enum Kind {
        BASE,
        PRINTABLE,
        RENAME,
        /** @since 1.19.0 */
        TRAIT_LIST
    }

    /** What a trait list shows with no {@link #entry(String)} set: the trait's name. */
    public static final String DEFAULT_ENTRY = "$name";
    /** What goes between a trait list's entries on one line with no separator given. */
    public static final String DEFAULT_SEPARATOR = ", ";
    /**
     * What goes between a {@link #sameLine() same-line} trait list and the text it shares a
     * line with, when not given.
     *
     * @since 1.24.0
     */
    public static final String DEFAULT_LIST_SEPARATOR = " | ";

    /**
     * What goes between an array's values when they are joined, when not given.
     *
     * @since 1.31.0
     */
    public static final String DEFAULT_ARRAY_SEPARATOR = ", ";
    /**
     * Each sub-line of an array shown as a {@link ArrayLayout#SUBLIST sub-list}, when not given;
     * {@code $value} stands for the value.
     *
     * @since 1.31.0
     */
    public static final String DEFAULT_SUBENTRY = "  - $value";

    private final Kind kind;
    private final String id;
    private final String template;
    private List<String> valueTags;
    private String name;
    private String description = "";
    private String category = "Other";
    private Material icon = Material.PAPER;
    private int weight;
    private OnTransform onTransform = OnTransform.DROP;
    private List<String> categories = List.of();
    private ExtraLorePosition position;
    private String header = "";
    private String prefix = "";
    private String listEntry = "";
    private String entry = DEFAULT_ENTRY;
    private String separator = DEFAULT_SEPARATOR;
    private boolean inline;
    private boolean joined;
    private boolean sameLine;
    private String listSeparator = DEFAULT_LIST_SEPARATOR;
    private boolean hidden;
    private ArrayLayout arrays = ArrayLayout.JOINED;
    private String arraySeparator = DEFAULT_ARRAY_SEPARATOR;
    private String subentry = DEFAULT_SUBENTRY;
    private ArrayLayout listArrays;
    private String listSubentry;

    private TraitDefinition(Kind kind, String id, String template, List<String> valueTags) {
        this.kind = kind;
        this.id = Objects.requireNonNull(id, "id");
        this.template = template;
        this.valueTags = List.copyOf(valueTags);
        this.name = id;
    }

    /** A plain trait with this id. */
    public static @NotNull TraitDefinition base(@NotNull String id) {
        return new TraitDefinition(Kind.BASE, id, null, List.of());
    }

    /**
     * A trait that prints {@code template} as a lore line, with {@code $1}, {@code $2}...
     * replaced by the item's values of {@code valueTags}, in order. Every value tag must be
     * registered when the trait is.
     */
    public static @NotNull TraitDefinition printable(@NotNull String id, @NotNull String template,
                                                        @NotNull List<String> valueTags) {
        return new TraitDefinition(Kind.PRINTABLE, id, Objects.requireNonNull(template, "template"), valueTags);
    }

    /** A trait that adds {@code prefix} (MiniMessage) in front of the item's name. */
    public static @NotNull TraitDefinition rename(@NotNull String id, @NotNull String prefix) {
        return new TraitDefinition(Kind.RENAME, id, Objects.requireNonNull(prefix, "prefix"), List.of());
    }

    /**
     * The tags whose values belong to this trait, in order, replacing any set before. A
     * printable trait prints them as {@code $1}, {@code $2}...; the other kinds only reference
     * them, for trait lists to show. Every value tag must be registered when the trait is.
     * Adding the trait to an item gives it empty values for those of these tags it doesn't
     * have yet, keeping the values it has. Empty when not set.
     *
     * @since 1.18.0
     */
    public @NotNull TraitDefinition valueTags(@NotNull List<String> valueTags) {
        this.valueTags = List.copyOf(Objects.requireNonNull(valueTags, "valueTags"));
        return this;
    }

    /**
     * A trait list: on an item that has it, it lists the item's other traits whose
     * {@link #category(String) category} is one of {@code categories} (case ignored), in the
     * order they were configured or registered, at {@code position} and in the colour of that
     * lore section (the physical one after the traits). Trait lists never list each other, a
     * list with nothing to show draws nothing, and {@code /si trait view} leaves them out
     * unless {@link #hidden(boolean) hidden(false)} is set.
     *
     * @since 1.19.0
     */
    public static @NotNull TraitDefinition traitList(@NotNull String id, @NotNull List<String> categories,
                                                     @NotNull ExtraLorePosition position) {
        TraitDefinition definition = new TraitDefinition(Kind.TRAIT_LIST, id, null, List.of());
        definition.categories = List.copyOf(Objects.requireNonNull(categories, "categories"));
        definition.position = Objects.requireNonNull(position, "position");
        definition.hidden = true;
        return definition;
    }

    /**
     * For trait lists, the first text of the list, MiniMessage; none when not set.
     *
     * @since 1.19.0
     */
    public @NotNull TraitDefinition header(@NotNull String header) {
        this.header = Objects.requireNonNull(header, "header");
        return this;
    }

    /**
     * For trait lists, what goes before every entry, MiniMessage, such as {@code "- "};
     * nothing when not set.
     *
     * @since 1.22.0
     */
    public @NotNull TraitDefinition prefix(@NotNull String prefix) {
        this.prefix = Objects.requireNonNull(prefix, "prefix");
        return this;
    }

    /**
     * For any kind, how a trait list prints this trait, in place of the list's
     * {@link #entry(String) entry}, like {@code listentry} in config.yml. It takes the same
     * placeholders, so a trait with two value tags can be {@code "$name $ref1{, $ref2}"}.
     * Not set, the list's entry is used.
     *
     * @since 1.22.0
     */
    public @NotNull TraitDefinition listEntry(@NotNull String listEntry) {
        this.listEntry = Objects.requireNonNull(listEntry, "listEntry");
        return this;
    }

    /**
     * For trait lists, the text of each listed trait, MiniMessage: {@code $name} and
     * {@code $description} are the trait's, {@code $ref1}, {@code $ref2}... the item's values of
     * its {@link #valueTags(List) value tags}. Text in braces that holds a {@code $ref}, such as
     * {@code "{, $ref2}"}, is left out whole when any of its {@code $ref}s has no value; any
     * other {@code $ref} without a value is left out with the spaces before it. A trait's own
     * {@link #listEntry(String) list entry} wins over this. {@link #DEFAULT_ENTRY} when not set.
     *
     * @since 1.19.0
     */
    public @NotNull TraitDefinition entry(@NotNull String entry) {
        this.entry = Objects.requireNonNull(entry, "entry");
        return this;
    }

    /**
     * For trait lists, puts the entries on shared lines with {@code separator} between them,
     * wrapped at 45 letters without splitting an entry, the header first on the first line.
     * Without it each entry takes a line of its own, under the header.
     *
     * @since 1.19.0
     */
    public @NotNull TraitDefinition inline(@NotNull String separator) {
        this.separator = Objects.requireNonNull(separator, "separator");
        this.inline = true;
        return this;
    }

    /**
     * For trait lists, and since 1.31.0 printable traits, draws the lines right against
     * their lore section, with no blank line between them, so they read as part of the
     * section. Without it they are a paragraph of their own.
     *
     * @since 1.19.0
     */
    public @NotNull TraitDefinition joined() {
        this.joined = true;
        return this;
    }

    /**
     * For trait lists and, since 1.31.0, printable traits, like {@code spacing: sameline}: {@link #sameLine(String)} with
     * {@link #DEFAULT_LIST_SEPARATOR}.
     *
     * @since 1.24.0
     */
    public @NotNull TraitDefinition sameLine() {
        return sameLine(DEFAULT_LIST_SEPARATOR);
    }

    /**
     * For trait lists and, since 1.31.0, printable traits, puts the list on the same line as the text it meets, with
     * {@code separator} between them, like {@code spacing: sameline} and
     * {@code listseparator} in config.yml. Below a section or after the traits the list goes
     * on from the last line of the section or the list before it; above a section it goes on
     * from the list before it, and the section's first line goes on from the list. The line
     * wraps at 45 letters between whole entries and words, a new line starting without the
     * separator. This wins over {@link #joined()}.
     *
     * @since 1.24.0
     */
    public @NotNull TraitDefinition sameLine(@NotNull String separator) {
        this.listSeparator = Objects.requireNonNull(separator, "separator");
        this.sameLine = true;
        return this;
    }

    /**
     * Where a printable trait's lines or a trait list go, like {@code position} in config.yml.
     * A printable trait goes right {@link ExtraLorePosition#afterLore() after the lore} and a
     * trait list after the traits when not set.
     *
     * @since 1.31.0
     */
    public @NotNull TraitDefinition position(@NotNull ExtraLorePosition position) {
        this.position = Objects.requireNonNull(position, "position");
        return this;
    }

    /**
     * For printable traits and trait lists, how the values of array tags are shown, like
     * {@code arrays} in config.yml; {@link ArrayLayout#JOINED joined} when not set. An inline
     * trait list shows a sub-list as entries.
     *
     * @since 1.31.0
     */
    public @NotNull TraitDefinition arrays(@NotNull ArrayLayout arrays) {
        this.arrays = Objects.requireNonNull(arrays, "arrays");
        return this;
    }

    /**
     * For printable traits and trait lists, what goes between an array's joined values, like
     * {@code arrayseparator}; {@link #DEFAULT_ARRAY_SEPARATOR} when not set.
     *
     * @since 1.31.0
     */
    public @NotNull TraitDefinition arraySeparator(@NotNull String arraySeparator) {
        this.arraySeparator = Objects.requireNonNull(arraySeparator, "arraySeparator");
        return this;
    }

    /**
     * For printable traits and trait lists, each sub-line of an array shown as a sub-list,
     * MiniMessage with {@code $value} for the value, like {@code subentry};
     * {@link #DEFAULT_SUBENTRY} when not set.
     *
     * @since 1.31.0
     */
    public @NotNull TraitDefinition subentry(@NotNull String subentry) {
        this.subentry = Objects.requireNonNull(subentry, "subentry");
        return this;
    }

    /**
     * How trait lists show this trait's array values, in place of the list's own
     * {@link #arrays(ArrayLayout)}, like {@code listarrays}; the list's when not set.
     *
     * @since 1.31.0
     */
    public @NotNull TraitDefinition listArrays(@NotNull ArrayLayout listArrays) {
        this.listArrays = Objects.requireNonNull(listArrays, "listArrays");
        return this;
    }

    /**
     * The sub-line trait lists use for this trait's array values, in place of the list's own
     * {@link #subentry(String)}, like {@code listsubentry}; the list's when not set.
     *
     * @since 1.31.0
     */
    public @NotNull TraitDefinition listSubentry(@NotNull String listSubentry) {
        this.listSubentry = Objects.requireNonNull(listSubentry, "listSubentry");
        return this;
    }

    /** The name shown in menus; the id when not set. */
    public @NotNull TraitDefinition name(@NotNull String name) {
        this.name = Objects.requireNonNull(name, "name");
        return this;
    }

    /** The description shown in menus; empty when not set. */
    public @NotNull TraitDefinition description(@NotNull String description) {
        this.description = Objects.requireNonNull(description, "description");
        return this;
    }

    /** The group the trait is listed under, config.yml's {@code traittype}; "Other" when not set. */
    public @NotNull TraitDefinition category(@NotNull String category) {
        this.category = Objects.requireNonNull(category, "category");
        return this;
    }

    /** The item shown for the trait in menus; paper when not set. */
    public @NotNull TraitDefinition icon(@NotNull Material icon) {
        this.icon = Objects.requireNonNull(icon, "icon");
        return this;
    }

    /**
     * For printable traits, where the line goes among the item's printed lines; for trait
     * lists, their order among the lists at one position, highest first. 0 when not set.
     */
    public @NotNull TraitDefinition weight(int weight) {
        this.weight = weight;
        return this;
    }

    /**
     * Whether the trait stays on an item when it transforms; {@link OnTransform#DROP} when not set.
     *
     * @since 1.16.0
     */
    public @NotNull TraitDefinition onTransform(@NotNull OnTransform onTransform) {
        this.onTransform = Objects.requireNonNull(onTransform, "onTransform");
        return this;
    }

    /**
     * Whether {@code /si trait view} and {@code /si details} leave the trait out, like
     * {@code hidden: true} in config.yml. The item still has the trait, it still prints its
     * lore and trait lists still list it. False when not set, except for trait lists.
     *
     * @since 1.21.0
     */
    public @NotNull TraitDefinition hidden(boolean hidden) {
        this.hidden = hidden;
        return this;
    }

    public @NotNull Kind kind() {
        return kind;
    }

    public @NotNull String id() {
        return id;
    }

    /** The printed line of a printable trait or the name prefix of a rename trait; null for the other kinds. */
    public String template() {
        return template;
    }

    /** The tags whose values belong to this trait; empty when none are set. */
    public @NotNull List<String> valueTags() {
        return valueTags;
    }

    public @NotNull String name() {
        return name;
    }

    public @NotNull String description() {
        return description;
    }

    public @NotNull String category() {
        return category;
    }

    public @NotNull Material icon() {
        return icon;
    }

    public int weight() {
        return weight;
    }

    /**
     * Whether the trait stays on an item when it transforms.
     *
     * @since 1.16.0
     */
    public @NotNull OnTransform onTransform() {
        return onTransform;
    }

    /**
     * The categories a trait list shows; empty for the other kinds.
     *
     * @since 1.19.0
     */
    public @NotNull List<String> categories() {
        return categories;
    }

    /**
     * Where a trait list or a printable trait's lines go: as {@link #position(ExtraLorePosition)}
     * set it, or else after the lore for a printable trait and after the traits for the others.
     *
     * @since 1.19.0
     */
    public @NotNull ExtraLorePosition position() {
        if (position != null) {
            return position;
        }
        return Kind.PRINTABLE.equals(kind) ? ExtraLorePosition.afterLore() : ExtraLorePosition.afterTraits();
    }

    /**
     * A trait list's header; empty when it has none.
     *
     * @since 1.19.0
     */
    public @NotNull String header() {
        return header;
    }

    /**
     * What goes before every entry of a trait list; empty when nothing does.
     *
     * @since 1.22.0
     */
    public @NotNull String prefix() {
        return prefix;
    }

    /**
     * How trait lists print this trait; empty when they use their own entry.
     *
     * @since 1.22.0
     */
    public @NotNull String listEntry() {
        return listEntry;
    }

    /**
     * The text of each entry of a trait list.
     *
     * @since 1.19.0
     */
    public @NotNull String entry() {
        return entry;
    }

    /**
     * Whether a trait list puts its entries on shared lines.
     *
     * @since 1.19.0
     */
    public boolean isInline() {
        return inline;
    }

    /**
     * What goes between a trait list's entries on one line.
     *
     * @since 1.19.0
     */
    public @NotNull String separator() {
        return separator;
    }

    /**
     * Whether a trait list sits right against its section.
     *
     * @since 1.19.0
     */
    public boolean isJoined() {
        return joined;
    }

    /**
     * Whether a trait list shares a line with the text it meets.
     *
     * @since 1.24.0
     */
    public boolean isSameLine() {
        return sameLine;
    }

    /**
     * What goes between a same-line trait list and the text it shares a line with.
     *
     * @since 1.24.0
     */
    public @NotNull String listSeparator() {
        return listSeparator;
    }

    /**
     * Whether the trait is left out of {@code /si trait view} and {@code /si details}.
     *
     * @since 1.21.0
     */
    public boolean isHidden() {
        return hidden;
    }

    /**
     * How a printable trait or trait list shows array values.
     *
     * @since 1.31.0
     */
    public @NotNull ArrayLayout arrays() {
        return arrays;
    }

    /**
     * What goes between an array's joined values.
     *
     * @since 1.31.0
     */
    public @NotNull String arraySeparator() {
        return arraySeparator;
    }

    /**
     * Each sub-line of an array shown as a sub-list.
     *
     * @since 1.31.0
     */
    public @NotNull String subentry() {
        return subentry;
    }

    /**
     * How trait lists show this trait's array values; empty when they use their own way.
     *
     * @since 1.31.0
     */
    public @NotNull Optional<ArrayLayout> listArrays() {
        return Optional.ofNullable(listArrays);
    }

    /**
     * The sub-line trait lists use for this trait's array values; empty when they use their own.
     *
     * @since 1.31.0
     */
    public @NotNull Optional<String> listSubentry() {
        return Optional.ofNullable(listSubentry);
    }
}
