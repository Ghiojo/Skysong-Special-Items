package org.skysongdev.skysongitems.utils;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.api.TagType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * The tags an item can carry and the data type of each: the built-in tags the plugin
 * relies on, the ones configured in the {@code tags} section of config.yml, and the ones
 * other plugins register through the API.
 *
 * <p>Each load builds new maps and swaps them in at once, so lookups from any thread
 * see either the old tags or the new ones, never a half-loaded registry. Tags are
 * also indexed by their lowercased key name, so looking one up by id costs one map
 * lookup however many tags are configured.
 */
public class TagRegistry {
    /** The config.yml key that makes {@code /si tag add} skip a value an array already has. */
    public static final String DISTINCT_KEY = "distinct";

    private volatile Snapshot snapshot = new Snapshot(Collections.emptyMap(), Collections.emptyMap(),
            Collections.emptySet(), Collections.emptyMap(), Collections.emptySet(), Collections.emptySet());

    /**
     * The registered tags and their id index, published together, with the built-in keys,
     * the plugin that registered each tag (config.yml and built-in tags have none) and the
     * tags that stay on an item when it transforms, and the arrays that never hold a value twice.
     */
    private record Snapshot(Map<NamespacedKey, PersistentDataType<?, ?>> types, Map<String, NamespacedKey> keysById,
                            Set<NamespacedKey> builtIn, Map<NamespacedKey, String> owners, Set<NamespacedKey> kept,
                            Set<NamespacedKey> distinct) {
    }

    /**
     * Replaces the registered tags with the built-in ones and the ones in the config.
     * A configured tag with a missing or unknown type is skipped with a warning, since
     * its value could be neither stored nor read.
     */
    public void load(ConfigurationSection config, Logger logger) {
        Map<NamespacedKey, PersistentDataType<?, ?>> loaded = new LinkedHashMap<>();
        Set<String> ids = config.getConfigurationSection("tags").getKeys(false);
        registerBuiltInTags(loaded);
        Set<NamespacedKey> builtIn = new HashSet<>(loaded.keySet());
        Set<NamespacedKey> kept = new HashSet<>();
        Set<NamespacedKey> distinct = new HashSet<>();
        for (String id : ids) {
            String typeName = config.getString("tags." + id + ".type");
            TagType type = TagTypes.parse(typeName);
            if (type == null) {
                logger.warning("Skipping tag " + id + ": unknown type '" + typeName + "' (use int, string, float, bool,"
                        + " or int_array, string_array, float_array, bool_array).");
                continue;
            }
            NamespacedKey key = ItemKeys.named(config.getString("tags." + id + ".namespace"));
            loaded.put(key, TagTypes.dataType(type));
            if (config.getBoolean("tags." + id + "." + TraitRegistry.KEEP_ON_TRANSFORM_KEY)) {
                kept.add(key);
            }
            if (type.isArray() && config.getBoolean("tags." + id + "." + DISTINCT_KEY)) {
                distinct.add(key);
            }
        }
        swapIn(loaded, builtIn, new HashMap<>(), kept, distinct);
    }

    /**
     * Publishes the loaded tags. When two tags share a key name in different
     * namespaces, lookups by id find the one registered first, so a built-in tag
     * wins over a configured one.
     */
    private void swapIn(Map<NamespacedKey, PersistentDataType<?, ?>> loaded, Set<NamespacedKey> builtIn,
                        Map<NamespacedKey, String> owners, Set<NamespacedKey> kept, Set<NamespacedKey> distinct) {
        Map<String, NamespacedKey> index = new HashMap<>();
        for (NamespacedKey key : loaded.keySet()) {
            index.putIfAbsent(normalise(key.getKey()), key);
        }
        snapshot = new Snapshot(Collections.unmodifiableMap(loaded), Collections.unmodifiableMap(index),
                Collections.unmodifiableSet(builtIn), Collections.unmodifiableMap(owners),
                Collections.unmodifiableSet(kept), Collections.unmodifiableSet(distinct));
    }

    /**
     * Adds a tag registered by another plugin, after the built-in and configured ones.
     * The caller checks the registration is allowed first.
     *
     * @param keptOnTransform whether the tag stays on an item when it transforms
     */
    public void register(NamespacedKey key, TagType type, String owner, boolean keptOnTransform) {
        register(key, type, owner, keptOnTransform, false);
    }

    /**
     * Adds a tag registered by another plugin; a distinct array tag never holds one value twice.
     */
    public void register(NamespacedKey key, TagType type, String owner, boolean keptOnTransform, boolean distinctValues) {
        Snapshot current = snapshot;
        Map<NamespacedKey, PersistentDataType<?, ?>> types = new LinkedHashMap<>(current.types());
        Map<NamespacedKey, String> owners = new HashMap<>(current.owners());
        Set<NamespacedKey> kept = new HashSet<>(current.kept());
        Set<NamespacedKey> distinct = new HashSet<>(current.distinct());
        types.put(key, TagTypes.dataType(type));
        owners.put(key, owner);
        if (keptOnTransform) {
            kept.add(key);
        }
        if (distinctValues) {
            distinct.add(key);
        }
        swapIn(types, current.builtIn(), owners, kept, distinct);
    }

    /** Adds a tag registered by another plugin that is dropped when its item transforms. */
    public void register(NamespacedKey key, TagType type, String owner) {
        register(key, type, owner, false);
    }

    /** Removes every tag the named plugin registered. */
    public void removeOwnedBy(String owner) {
        Snapshot current = snapshot;
        if (!current.owners().containsValue(owner)) {
            return;
        }
        Map<NamespacedKey, PersistentDataType<?, ?>> types = new LinkedHashMap<>(current.types());
        Map<NamespacedKey, String> owners = new HashMap<>(current.owners());
        Set<NamespacedKey> kept = new HashSet<>(current.kept());
        Set<NamespacedKey> distinct = new HashSet<>(current.distinct());
        owners.entrySet().removeIf(entry -> {
            boolean owned = entry.getValue().equals(owner);
            if (owned) {
                types.remove(entry.getKey());
                kept.remove(entry.getKey());
                distinct.remove(entry.getKey());
            }
            return owned;
        });
        swapIn(types, current.builtIn(), owners, kept, distinct);
    }

    /**
     * Puts the other registry's tags in use here in one step, so code holding this
     * registry sees a load built elsewhere without ever seeing it half-built.
     */
    public void replaceWith(TagRegistry other) {
        snapshot = other.snapshot;
    }

    /** Whether this key is one of the tags the plugin itself relies on. */
    public boolean isBuiltIn(NamespacedKey key) {
        return snapshot.builtIn().contains(key);
    }

    /** Whether the tag stays on an item when the item transforms, as config.yml or its plugin set it. */
    public boolean isKeptOnTransform(NamespacedKey key) {
        return snapshot.kept().contains(key);
    }

    /** Whether the tag is an array that {@code /si tag add} never gives a value it already has. */
    public boolean isDistinct(NamespacedKey key) {
        return snapshot.distinct().contains(key);
    }

    /** The name of the plugin that registered the tag, or null for a built-in, configured or unknown tag. */
    public String ownerOf(NamespacedKey key) {
        return snapshot.owners().get(key);
    }


    private static String normalise(String id) {
        return id.toLowerCase(Locale.ROOT);
    }

    private static void registerBuiltInTags(Map<NamespacedKey, PersistentDataType<?, ?>> builtIn) {
        builtIn.put(ItemKeys.MAX_CHARGES, PersistentDataType.INTEGER);
        builtIn.put(ItemKeys.CHARGES, PersistentDataType.INTEGER);
        builtIn.put(ItemKeys.CAN_ADD_CHARGES, PersistentDataType.BOOLEAN);
        builtIn.put(ItemKeys.MAX_ITEM_HP, PersistentDataType.INTEGER);
        builtIn.put(ItemKeys.ITEM_HP, PersistentDataType.INTEGER);
        builtIn.put(ItemKeys.VERSION, PersistentDataType.STRING);
        builtIn.put(ItemKeys.LORE, PersistentDataType.STRING);
        builtIn.put(ItemKeys.NAME, PersistentDataType.STRING);
        builtIn.put(ItemKeys.BOUND_BOOK, PersistentDataType.INTEGER);
        builtIn.put(ItemKeys.PERMISSION, PersistentDataType.STRING);
        builtIn.put(ItemKeys.FURNITURE_MODEL, PersistentDataType.STRING);
        builtIn.put(ItemKeys.SHIFT_RIGHT_CLICKABLE, PersistentDataType.BOOLEAN);
        builtIn.put(ItemKeys.MATERIAL_ID, PersistentDataType.STRING);
        builtIn.put(ItemKeys.ON_CONSUMPTION, PersistentDataType.STRING);
        builtIn.put(ItemKeys.DYE_COLOR, PersistentDataType.INTEGER);
    }

    /** Whether a tag's key matches this id, ignoring case and namespace. */
    public boolean contains(String id) {
        return getKey(id) != null;
    }

    /** Whether this exact key is a registered tag. */
    public boolean contains(NamespacedKey key) {
        return snapshot.types().containsKey(key);
    }

    /** The key of the tag matching this id, ignoring case and namespace, or null when there is none. */
    public NamespacedKey getKey(String id) {
        if (id == null) {
            return null;
        }
        return snapshot.keysById().get(normalise(id));
    }

    /**
     * The tag matching this id, ignoring case and namespace, with its data type; null
     * when there is none. Key and type come from the same load, even while a reload runs.
     */
    public RegisteredTag find(String id) {
        if (id == null) {
            return null;
        }
        Snapshot current = snapshot;
        NamespacedKey key = current.keysById().get(normalise(id));
        return key == null ? null : new RegisteredTag(key, current.types().get(key));
    }

    /** Every tag id, the lowercased key name {@link #getKey(String)} finds it by. */
    public Set<String> getIds() {
        return snapshot.keysById().keySet();
    }

    /** A registered tag: the key its value is stored under and the value's data type. */
    public record RegisteredTag(NamespacedKey key, PersistentDataType<?, ?> type) {
    }

    /** The data type of the tag with this key, or null when it is not registered. */
    public PersistentDataType<?, ?> getType(NamespacedKey key) {
        return snapshot.types().get(key);
    }

    /** Every registered tag key. */
    public Set<NamespacedKey> getKeys() {
        return snapshot.types().keySet();
    }

    /** The registered tags present on the item; empty for no item or air. */
    public List<NamespacedKey> getTagsIn(ItemStack item) {
        List<NamespacedKey> tags = new ArrayList<>();
        if (item == null || item.getType() == Material.AIR) {
            return tags;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return tags;
        }
        Map<NamespacedKey, PersistentDataType<?, ?>> registered = snapshot.types();
        for (NamespacedKey key : meta.getPersistentDataContainer().getKeys()) {
            if (registered.containsKey(key)) {
                tags.add(key);
            }
        }
        return tags;
    }
}
