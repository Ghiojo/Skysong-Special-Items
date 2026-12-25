package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.components.SavedComponents;
import org.skysongdev.skysongitems.timer.ItemTimerStore;
import org.skysongdev.skysongitems.timer.TimerTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

public class SkysongItem {
    private String name;
    private ArrayList<String> lore;
    private String type;
    private NamespacedKey itemModel;
    private String deleted;
    private String traits;
    // Each tag is stored with its own value so the two can never get out of step.
    private LinkedHashMap<NamespacedKey, String> tagValues;
    private CustomModelData customModelData;
    private SavedComponents components = SavedComponents.NONE;
    private List<TimerTemplate> timers = List.of();
    private @Nullable String furnitureId;

    public SkysongItem(String name, ArrayList<String> lore, String type, NamespacedKey itemModel, String deleted, String traits, Map<NamespacedKey, String> tagValues) {
        this.name = name;
        this.lore = lore;
        this.type = type;
        this.itemModel = itemModel;
        this.deleted = deleted;
        this.traits = traits;
        this.tagValues = new LinkedHashMap<>(tagValues);
        this.customModelData = null;
    }

    /** Copies another item, so subclasses can add their own fields to a loaded base item. */
    protected SkysongItem(SkysongItem other) {
        this.name = other.name;
        this.lore = other.lore;
        this.type = other.type;
        this.itemModel = other.itemModel;
        this.deleted = other.deleted;
        this.traits = other.traits;
        this.tagValues = new LinkedHashMap<>(other.tagValues);
        this.customModelData = other.customModelData;
        this.timers = other.timers;
        this.components = other.components;
        this.furnitureId = other.furnitureId;
    }

    /** Returns a copy of this item that makes items with this CraftEngine furniture id, or none for null. */
    public SkysongItem withFurnitureId(@Nullable String furnitureId) {
        SkysongItem copy = new SkysongItem(this);
        copy.furnitureId = furnitureId;
        return copy;
    }

    /** The CraftEngine id, such as a furniture's, that items made from this one carry; null for none. */
    public @Nullable String getFurnitureId() {
        return furnitureId;
    }

    /** Returns a copy of this item that starts these timers on every item made from it. */
    public SkysongItem withTimers(List<TimerTemplate> timers) {
        SkysongItem copy = new SkysongItem(this);
        copy.timers = List.copyOf(timers);
        return copy;
    }

    /** The timers every item made from this one starts with, counted from when it is made. Immutable. */
    public List<TimerTemplate> getTimers() {
        return timers;
    }

    /** Returns a copy of this item with the given custom model data. */
    public SkysongItem withCustomModelData(CustomModelData customModelData) {
        SkysongItem copy = new SkysongItem(this);
        copy.customModelData = customModelData;
        return copy;
    }

    /** Returns a copy of this item that gives these vanilla components to every item made from it. */
    public SkysongItem withComponents(SavedComponents components) {
        SkysongItem copy = new SkysongItem(this);
        copy.components = components;
        return copy;
    }

    /** The vanilla components every item made from this one gets, such as max_stack_size. */
    public SavedComponents getComponents() {
        return components;
    }

    public SkysongItem(ItemStack item){
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer dataContainer = meta.getPersistentDataContainer();
        ItemData data = new ItemData(dataContainer);

        this.name = dataContainer.get(ItemKeys.NAME, PersistentDataType.STRING);
        this.lore = new ArrayList<String>(data.getLoreSections());
        this.type = item.getType().name();
        this.itemModel = meta.getItemModel();
        this.deleted = data.getDeletedLines();
        this.traits = data.getTraitsText();
        this.tagValues = new LinkedHashMap<>();
        for(NamespacedKey tag : getPlugin().getTagRegistry().getTagsIn(item)) {
            Object returnValue = dataContainer.get(tag, getPlugin().getTagRegistry().getType(tag));
            if (returnValue instanceof String || returnValue instanceof Integer
                    || returnValue instanceof Float || returnValue instanceof Boolean) {
                tagValues.put(tag, String.valueOf(returnValue));
            } else if (returnValue instanceof List<?> values) {
                tagValues.put(tag, TagText.ofArray(values));
            }
        }

        this.customModelData = meta.hasCustomModelDataComponent() ? CustomModelData.ofComponent(meta.getCustomModelDataComponent()) : null;
        // Saved as spans, never dates: each item made from this one starts its own clock.
        this.timers = TimerTemplate.allOf(ItemTimerStore.read(dataContainer));
        this.components = getPlugin().getComponentEditor().saved(item);
        this.furnitureId = getPlugin().getCraftEngine().flatMap(craftEngine -> craftEngine.idOf(item)).orElse(null);
    }

    public String getName() {
        return name;
    }

    public String getFormattedName(){
        // Remove Minecraft color codes (&#HEX and &LETTER)
        if(name == null) return "no-name";
        String sanitized = MiniMessage.miniMessage().stripTags(name)
                .replaceAll("(?i)&#[a-f0-9]{6}", "") // Remove &#HEX codes
                .replaceAll("&[a-z0-9]", "");       // Remove &LETTER codes

        // Remove any character that isn't a letter or space
        sanitized = sanitized.replaceAll("[^a-zA-Z\\s]", "");

        // Replace spaces with underscores and convert to lowercase
        return sanitized.replace(" ", "_").toLowerCase();
    }

    public ArrayList<String> getLore() {
        return lore;
    }

    public String getType() {
        return type;
    }

    public NamespacedKey getItemModel() {
        return itemModel;
    }

    public String getDeleted() {
        return deleted;
    }

    public String getTraits() {
        return traits;
    }

    /**
     * Pairs the tag ids and values read from an item file by position. Tags
     * that are not configured in config.yml are skipped together with their
     * value, and a tag without a value, or a null one, is skipped.
     */
    public static LinkedHashMap<NamespacedKey, String> pairTagValues(List<String> tagIds, List<String> values) {
        LinkedHashMap<NamespacedKey, String> pairs = new LinkedHashMap<>();
        for (int i = 0; i < tagIds.size() && i < values.size(); i++) {
            NamespacedKey tag = getPlugin().getTagRegistry().getKey(tagIds.get(i));
            if (tag != null && values.get(i) != null) {
                pairs.put(tag, values.get(i));
            }
        }
        return pairs;
    }

    /** The item's tags and their values, in the order they were added. */
    public Map<NamespacedKey, String> getTagValues() {
        return Collections.unmodifiableMap(tagValues);
    }

    public ArrayList<NamespacedKey> getTags() {
        return new ArrayList<>(tagValues.keySet());
    }

    public ArrayList<String> getTagsAsStrings(){
        ArrayList<String> tagStrings = new ArrayList<>();
        for (NamespacedKey tag : tagValues.keySet()) {
            tagStrings.add(tag.value());
        }
        return tagStrings;
    }

    /** The tag values, in the same order as {@link #getTags()}. */
    public ArrayList<String> getValues() {
        return new ArrayList<>(tagValues.values());
    }

    public CustomModelData getCustomModelData() {
        return customModelData;
    }
}
