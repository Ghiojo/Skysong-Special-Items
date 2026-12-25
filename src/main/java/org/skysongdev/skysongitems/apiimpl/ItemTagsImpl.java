package org.skysongdev.skysongitems.apiimpl;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.api.ItemCharges;
import org.skysongdev.skysongitems.api.ItemTags;
import org.skysongdev.skysongitems.api.OnTransform;
import org.skysongdev.skysongitems.api.TagType;
import org.skysongdev.skysongitems.api.event.ItemChangeCause;
import org.skysongdev.skysongitems.timer.ItemTimerScheduler;
import org.skysongdev.skysongitems.timer.Timing;
import org.skysongdev.skysongitems.timer.action.BuiltInTimerActions;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.TagRegistry;
import org.skysongdev.skysongitems.utils.TagTypes;
import org.skysongdev.skysongitems.utils.TagRegistry.RegisteredTag;
import org.skysongdev.skysongitems.utils.TagText;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Reads tag values from items, resolving tag ids through the plugin's {@link TagRegistry},
 * and writes them through the {@link ItemEditor}.
 */
final class ItemTagsImpl implements ItemTags {
    /**
     * Tags the API never writes. Only {@code version} is one: it says which migration
     * steps {@code /si update} has run on the item, so writing it would make the item lie
     * about its own shape. Every other tag, {@code permission} included, is a plugin's to
     * write, the same as {@code /si tag set}.
     */
    private static final Set<NamespacedKey> PROTECTED = Set.of(ItemKeys.VERSION);

    /** The Java type of the values each tag type takes; a float tag takes any number. */
    private static final Map<TagType, Class<?>> VALUE_CLASSES = new EnumMap<>(Map.of(
            TagType.INT, Integer.class,
            TagType.FLOAT, Number.class,
            TagType.BOOL, Boolean.class,
            TagType.STRING, String.class));

    private final TagRegistry registry;
    private final ItemCharges charges;
    private final ItemEditor editor;
    private final ItemWrites.ItemCheck check;
    private final TimedWrites timed;

    ItemTagsImpl(TagRegistry registry, ItemCharges charges, ItemEditor editor, ItemWrites.ItemCheck check, TimedWrites timed) {
        this.registry = registry;
        this.charges = charges;
        this.editor = editor;
        this.check = check;
        this.timed = timed;
    }

    @Override
    public void set(Player holder, ItemStack item, String tagId, Object value) {
        set(holder, item, tagId, value, null);
    }

    @Override
    public void setFor(Player holder, ItemStack item, String tagId, Object value, String time) {
        set(holder, item, tagId, value, timed.timing(time));
    }

    /** Sets the tag, then removes it after the time, or keeps it for good without one. */
    private void set(Player holder, ItemStack item, String tagId, Object value, Timing timing) {
        check.require(item);
        RegisteredTag tag = writableTag(tagId);
        String text = asText(TagTypes.of(tag.type()), value, tagId);
        ItemWrites.requireDone(editor.editedBy(holder, ItemChangeCause.API).setTag(item, tagId, text), "tag " + tagId);
        timed.then(item, timing, BuiltInTimerActions.REMOVE_TAG.id(), tagId);
    }

    @Override
    public void add(Player holder, ItemStack item, String tagId, Number amount) {
        addText(holder, item, tagId, amount);
    }

    @Override
    public void addFor(Player holder, ItemStack item, String tagId, Number amount, String time) {
        Timing timing = timed.timing(time);
        String text = addText(holder, item, tagId, amount);
        timed.undoLater(item, timing, BuiltInTimerActions.ADD_TAG.id(), tagId, ItemTimerScheduler.negated(text));
    }

    /** Adds the amount to the tag, and returns it as the text the tag's parser read. */
    private String addText(Player holder, ItemStack item, String tagId, Number amount) {
        check.require(item);
        RegisteredTag tag = writableTag(tagId);
        TagType type = TagTypes.of(tag.type());
        if (!TagType.INT.equals(type) && !TagType.FLOAT.equals(type)) {
            throw new IllegalArgumentException("The " + tagId + " tag holds " + type + " values, not numbers");
        }
        String text = asText(type, amount, tagId);
        ItemWrites.requireDone(editor.editedBy(holder, ItemChangeCause.API).addTag(item, tagId, text), "tag " + tagId);
        return text;
    }

    @Override
    public boolean remove(Player holder, ItemStack item, String tagId) {
        check.require(item);
        writableTag(tagId);
        return ItemEditor.Result.DONE.equals(editor.editedBy(holder, ItemChangeCause.API).removeTag(item, tagId));
    }

    /** The tag with this id, when it exists and the API may write it. */
    private RegisteredTag writableTag(String tagId) {
        RegisteredTag tag = registry.find(tagId);
        if (tag == null) {
            throw new IllegalArgumentException("There is no tag " + tagId);
        }
        if (PROTECTED.contains(tag.key())) {
            throw new IllegalArgumentException("The " + tagId + " tag can't be written through the API");
        }
        return tag;
    }

    @Override
    public boolean addElement(Player holder, ItemStack item, String tagId, Object value) {
        return addElementText(holder, item, tagId, value).isPresent();
    }

    @Override
    public boolean addElementFor(Player holder, ItemStack item, String tagId, Object value, String time) {
        Timing timing = timed.timing(time);
        Optional<String> added = addElementText(holder, item, tagId, value);
        added.ifPresent(text -> timed.undoLater(item, timing, BuiltInTimerActions.REMOVE_ELEMENT.id(), tagId, text));
        return added.isPresent();
    }

    /** Adds the value to the array, and returns it in text form, or empty when a distinct array has it. */
    private Optional<String> addElementText(Player holder, ItemStack item, String tagId, Object value) {
        check.require(item);
        String text = elementText(arrayTag(tagId), value, tagId);
        ItemEditor.Result result = editor.editedBy(holder, ItemChangeCause.API).addElement(item, tagId, text);
        if (ItemEditor.Result.ALREADY_PRESENT.equals(result)) {
            return Optional.empty();
        }
        ItemWrites.requireDone(result, "tag " + tagId);
        return Optional.of(text);
    }

    @Override
    public boolean removeElement(Player holder, ItemStack item, String tagId, Object value) {
        check.require(item);
        return removeElementText(holder, item, tagId, elementText(arrayTag(tagId), value, tagId)).isPresent();
    }

    @Override
    public boolean removeElementFor(Player holder, ItemStack item, String tagId, Object value, String time) {
        Timing timing = timed.timing(time);
        check.require(item);
        Optional<String> removed = removeElementText(holder, item, tagId, elementText(arrayTag(tagId), value, tagId));
        removed.ifPresent(text -> timed.undoLater(item, timing, BuiltInTimerActions.ADD_ELEMENT.id(), tagId, text));
        return removed.isPresent();
    }

    @Override
    public boolean removeElementAt(Player holder, ItemStack item, String tagId, int index) {
        check.require(item);
        arrayTag(tagId);
        return index >= 0 && removeElementText(holder, item, tagId, "#" + (index + 1)).isPresent();
    }

    /** Takes the value off the array, and returns what it took off in text form, or empty when it had none. */
    private Optional<String> removeElementText(Player holder, ItemStack item, String tagId, String text) {
        Optional<String> removed = ItemEditor.removedElement(item, registry.find(tagId), text);
        ItemEditor.Result result = editor.editedBy(holder, ItemChangeCause.API).removeElement(item, tagId, text);
        if (ItemEditor.Result.MISSING.equals(result)) {
            return Optional.empty();
        }
        ItemWrites.requireDone(result, "tag " + tagId);
        return removed;
    }

    /** The type of the array tag with this id, when it exists, holds an array and the API may write it. */
    private TagType arrayTag(String tagId) {
        TagType type = TagTypes.of(writableTag(tagId).type());
        if (type == null || !type.isArray()) {
            throw new IllegalArgumentException("The " + tagId + " tag holds " + type + " values, not an array");
        }
        return type;
    }

    /** One value of this array type in the text form {@code /si tag add} takes. */
    private static String elementText(TagType arrayType, Object value, String tagId) {
        return TagText.ofArray(List.of(plainText(arrayType.elementType(), value, tagId)));
    }

    /**
     * The value as the text {@code /si tag set} takes, once it is checked to be the
     * Java type the tag's type stores: a list of its element type for an array tag.
     */
    private static String asText(TagType type, Object value, String tagId) {
        if (type != null && type.isArray() && value instanceof List<?> values) {
            return TagText.ofArray(values.stream().map(element -> plainText(type.elementType(), element, tagId)).toList());
        }
        String text = plainText(type, value, tagId);
        return TagType.STRING.equals(type) ? TagText.quote(text) : text;
    }

    /** A value of a type that isn't an array as plain text, once it is checked to fit the type. */
    private static String plainText(TagType type, Object value, String tagId) {
        Class<?> expected = type == null ? null : VALUE_CLASSES.get(type);
        if (expected == null || !expected.isInstance(value)) {
            throw new IllegalArgumentException("The " + tagId + " tag holds " + type + " values and can't hold " + value);
        }
        if (TagType.FLOAT.equals(type)) {
            return Float.toString(((Number) value).floatValue());
        }
        return value.toString();
    }

    @Override
    public OptionalInt getInt(ItemStack item, String tagId) {
        Integer value = read(item, tagId, PersistentDataType.INTEGER);
        return value == null ? OptionalInt.empty() : OptionalInt.of(value);
    }

    @Override
    public Optional<Float> getFloat(ItemStack item, String tagId) {
        return Optional.ofNullable(read(item, tagId, PersistentDataType.FLOAT));
    }

    @Override
    public Optional<Boolean> getBool(ItemStack item, String tagId) {
        return Optional.ofNullable(read(item, tagId, PersistentDataType.BOOLEAN));
    }

    @Override
    public Optional<String> getString(ItemStack item, String tagId) {
        return Optional.ofNullable(read(item, tagId, PersistentDataType.STRING));
    }

    @Override
    public Optional<List<Integer>> getIntArray(ItemStack item, String tagId) {
        return readArray(item, tagId, TagType.INT_ARRAY);
    }

    @Override
    public Optional<List<Float>> getFloatArray(ItemStack item, String tagId) {
        return readArray(item, tagId, TagType.FLOAT_ARRAY);
    }

    @Override
    public Optional<List<Boolean>> getBoolArray(ItemStack item, String tagId) {
        return readArray(item, tagId, TagType.BOOL_ARRAY);
    }

    @Override
    public Optional<List<String>> getStringArray(ItemStack item, String tagId) {
        return readArray(item, tagId, TagType.STRING_ARRAY);
    }

    /** The array tag's values on the item, when it holds this array type. */
    @SuppressWarnings("unchecked")
    private <E> Optional<List<E>> readArray(ItemStack item, String tagId, TagType type) {
        Object values = read(item, tagId, TagTypes.dataType(type));
        return Optional.ofNullable((List<E>) values).map(List::copyOf);
    }

    @Override
    public int sumInt(Iterable<ItemStack> items, String tagId, boolean onlyWithChargesLeft) {
        StoredValues.requireMainThread();
        NamespacedKey key = keyOfType(tagId, PersistentDataType.INTEGER);
        if (key == null) {
            return 0;
        }
        int total = 0;
        for (ItemStack item : items) {
            total += countOf(item, key, onlyWithChargesLeft);
        }
        return total;
    }

    /** The tag's value times the stack's amount, or 0 when the item does not count. */
    private int countOf(ItemStack item, NamespacedKey key, boolean onlyWithChargesLeft) {
        Integer value = StoredValues.read(item, key, PersistentDataType.INTEGER);
        if (value == null) {
            return 0;
        }
        if (onlyWithChargesLeft && !charges.hasLeft(item)) {
            return 0;
        }
        return value * item.getAmount();
    }

    @Override
    public boolean exists(String tagId) {
        return registry.contains(tagId);
    }

    @Override
    public Optional<TagType> type(String tagId) {
        RegisteredTag tag = registry.find(tagId);
        return tag == null ? Optional.empty() : Optional.ofNullable(TagTypes.of(tag.type()));
    }

    @Override
    public boolean isDistinct(String tagId) {
        RegisteredTag tag = registry.find(tagId);
        return tag != null && registry.isDistinct(tag.key());
    }

    @Override
    public Optional<OnTransform> onTransform(String tagId) {
        RegisteredTag tag = registry.find(tagId);
        if (tag == null) {
            return Optional.empty();
        }
        return Optional.of(registry.isKeptOnTransform(tag.key()) ? OnTransform.KEEP : OnTransform.DROP);
    }

    @Override
    public Set<String> ids() {
        return Set.copyOf(registry.getIds());
    }

    /** The tag's value on the item, or null when either is missing or the tag holds another type. */
    private <P, C> C read(ItemStack item, String tagId, PersistentDataType<P, C> type) {
        StoredValues.requireMainThread();
        NamespacedKey key = keyOfType(tagId, type);
        return key == null ? null : StoredValues.read(item, key, type);
    }

    /** The key of the tag with this id, or null when there is none or it holds another type. */
    private NamespacedKey keyOfType(String tagId, PersistentDataType<?, ?> type) {
        RegisteredTag tag = registry.find(tagId);
        return tag != null && type.equals(tag.type()) ? tag.key() : null;
    }
}
