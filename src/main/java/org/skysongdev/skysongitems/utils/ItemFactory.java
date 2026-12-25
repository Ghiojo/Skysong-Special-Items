package org.skysongdev.skysongitems.utils;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotionContents;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.integration.CraftEngineItemIds;
import org.skysongdev.skysongitems.timer.ItemTimer;
import org.skysongdev.skysongitems.timer.ItemTimerStore;
import org.skysongdev.skysongitems.timer.TimerOrigin;
import org.skysongdev.skysongitems.timer.TimerTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/** Builds item stacks from {@link SkysongItem} templates. */
public final class ItemFactory {
    private static boolean warnedWithoutCraftEngine;

    private ItemFactory() {
    }

    /**
     * Builds the item a template describes. Player heads get the template's skin,
     * potions get the template's colour. The template's timers start now.
     */
    public static ItemStack create(SkysongItem template) {
        return create(template, null);
    }

    /**
     * Builds the item a template describes, its timers counted from the origin instead of
     * now when they are on the origin's clock. The lore is drawn last, from everything the
     * item then stores, so it shows its trait lines and trait lists.
     */
    public static ItemStack create(SkysongItem template, @Nullable TimerOrigin origin) {
        ItemStack item = withFurnitureId(build(template), template.getFurnitureId());
        if (!template.getComponents().isEmpty()) {
            getPlugin().getComponentEditor().apply(item, template.getComponents(), getPlugin().getLogger()::warning);
        }
        List<ItemTimer> timers = startedTimers(template, origin);
        if (!timers.isEmpty()) {
            ItemTimerStore.write(item, timers);
        }
        ItemLoreRenderer.refresh(item);
        return item;
    }

    /**
     * The item with the template's CraftEngine id, when it has one and CraftEngine is
     * installed. Without CraftEngine the id stays in the saved item, off the items made,
     * and the first such item logs a warning.
     */
    private static ItemStack withFurnitureId(ItemStack item, @Nullable String furnitureId) {
        if (furnitureId == null) {
            return item;
        }
        Optional<CraftEngineItemIds> craftEngine = getPlugin().getCraftEngine();
        if (craftEngine.isPresent()) {
            return craftEngine.get().withId(item, furnitureId);
        }
        if (!warnedWithoutCraftEngine) {
            warnedWithoutCraftEngine = true;
            getPlugin().getLogger().warning("Saved items have furniture ids, such as " + furnitureId
                    + ", but CraftEngine is not installed, so the items made from them have none.");
        }
        return item;
    }

    /** The timers an item made from the template starts with, counted from the origin or now. */
    public static List<ItemTimer> startedTimers(SkysongItem template, @Nullable TimerOrigin origin) {
        return TimerTemplate.startAll(template.getTimers(), getPlugin().getTimerClocks(), origin);
    }

    private static ItemStack build(SkysongItem template) {
        // A template read from an item carries neither skin nor potion colour, even when its
        // type is a head or a potion, so the subclass decides and not the type.
        if (template instanceof SkysongSkullItem skull) {
            getPlugin().getLogger().info("Generating SkysongSkullItem with ID: " + skull.getId() + ", Player Name: " + skull.getPlayerName() + ", Texture: " + skull.getTexture());
            return create(template, skull, null);
        }
        if (template instanceof SkysongPotionItem potion) {
            getPlugin().getLogger().info("Generating SkysongPotionItem with color: " + potion.getColor());
            return create(template, null, potion.getColor());
        }
        return create(template, null, null);
    }

    /** True for items made by this plugin, which carry the {@link ItemKeys#VERSION} tag. */
    public static boolean isSkysongItem(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        // Reads the item's data in place instead of copying its meta.
        return item.getPersistentDataContainer().has(ItemKeys.VERSION, PersistentDataType.STRING);
    }

    /**
     * @param skull       the template as a skull, or null when the item gets no skin
     * @param potionColor the potion colour, or null when the item is not a coloured potion
     */
    private static ItemStack create(SkysongItem template, SkysongSkullItem skull, Color potionColor) {
        ItemStack item = new ItemStack(materialOf(template.getType()));
        ItemMeta meta = item.getItemMeta();
        applyTemplate(meta, template);

        if (skull != null && skull.getId() != null && !skull.getId().isEmpty()) {
            applySkin((SkullMeta) meta, skull);
            item.setItemMeta(meta);
            return item;
        }

        item.setItemMeta(meta);
        // A template read from an item that has no custom model data component leaves it unset.
        CustomModelData customModelData = template.getCustomModelData();
        if (customModelData != null && !customModelData.isEmpty()) {
            applyCustomModelData(item, customModelData);
        }
        if (potionColor != null) {
            applyPotionColor(item, potionColor);
        }
        return item;
    }

    /** The template's material, or {@link Material#BARRIER} when the name matches none. */
    static Material materialOf(String type) {
        Material material = Material.getMaterial(type.toUpperCase());
        return material == null ? Material.BARRIER : material;
    }

    /** Writes the template's name, lore, item model, traits, version and tags into the item meta. */
    static void applyTemplate(ItemMeta meta, SkysongItem template) {
        String name = template.getName();
        meta.displayName(getPlugin().getMiniMessage().deserialize(TextParser.translateColorCodes(TextParser.translateHexColorCodes("&#", "", name))).decoration(TextDecoration.ITALIC, false));
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, name);

        ItemData data = ItemData.from(meta);
        data.setLoreSections(template.getLore());
        String deleted = template.getDeleted();
        if (deleted != null && !deleted.isEmpty()) {
            data.setDeletedLines(deleted);
        }
        ItemLoreRenderer.renderSections(meta, template.getLore());

        NamespacedKey itemModel = template.getItemModel();
        if (itemModel != null) {
            meta.setItemModel(itemModel);
        }
        getPlugin().getLogger().warning("custommodeldata: " + itemModel);

        String traits = template.getTraits();
        if (traits != null && !traits.isEmpty()) {
            data.setTraitsText(traits);
        }

        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        applyTags(meta.getPersistentDataContainer(), template.getTagsAsStrings(), template.getValues());
    }

    /** Stores each configured tag with its value, converted to the tag's type. Unknown tags are skipped. */
    private static void applyTags(PersistentDataContainer container, List<String> tagIds, List<String> values) {
        TagRegistry tagRegistry = getPlugin().getTagRegistry();
        for (int i = 0; i < tagIds.size(); i++) {
            if (tagRegistry.contains(tagIds.get(i))) {
                applyTag(container, tagRegistry, tagIds.get(i), values.get(i));
            }
        }
    }

    private static void applyTag(PersistentDataContainer container, TagRegistry tagRegistry, String tagId, String value) {
        NamespacedKey key = tagRegistry.getKey(tagId);
        PersistentDataType<?, ?> type = tagRegistry.getType(key);
        if (TagTypes.isArray(type)) {
            TagValues.writeArray(container, key, TagTypes.of(type), TagText.elements(value), tagRegistry.isDistinct(key));
        } else if (PersistentDataType.BOOLEAN.equals(type)) {
            container.set(key, PersistentDataType.BOOLEAN, Boolean.valueOf(value));
        } else if (PersistentDataType.INTEGER.equals(type)) {
            container.set(key, PersistentDataType.INTEGER, Integer.valueOf(value));
        } else if (PersistentDataType.FLOAT.equals(type)) {
            container.set(key, PersistentDataType.FLOAT, Float.valueOf(value));
        } else if (PersistentDataType.STRING.equals(type)) {
            container.set(key, PersistentDataType.STRING, value);
        } else {
            getPlugin().getLogger().warning("Unknown tag type for tag: " + tagId);
        }
    }

    private static void applySkin(SkullMeta meta, SkysongSkullItem skull) {
        PlayerProfile profile = getPlugin().getServer().createProfile(UUID.fromString(skull.getId()), skull.getPlayerName());
        profile.setProperty(new ProfileProperty("textures", skull.getTexture()));
        meta.setPlayerProfile(profile);
    }

    private static void applyCustomModelData(ItemStack item, CustomModelData customModelData) {
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, io.papermc.paper.datacomponent.item.CustomModelData.customModelData()
                .addStrings(customModelData.getStrings())
                .addFloats(customModelData.getFloats())
                .addFlags(customModelData.getFlags())
                .addColors(customModelData.getColors()));
    }

    private static void applyPotionColor(ItemStack item, Color potionColor) {
        PotionContents contents = item.getData(DataComponentTypes.POTION_CONTENTS);
        PotionContents newContents = PotionContents.potionContents().potion(contents.potion()).customColor(potionColor).build();
        item.setData(DataComponentTypes.POTION_CONTENTS, newContents);
    }
}
