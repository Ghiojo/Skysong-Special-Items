package org.skysongdev.skysongitems.utils;

import org.bukkit.NamespacedKey;

import java.util.Set;

/**
 * Every persistent data key the plugin reads from or writes to an item.
 * <p>
 * The key names are stored on existing items, so changing a name here breaks
 * every item already in circulation.
 */
public final class ItemKeys {
    /**
     * The namespace Bukkit derives from this plugin's name in plugin.yml
     * ("Skysong_Items", lowercased). Spelled out so the keys do not depend on
     * the plugin instance being loaded first.
     */
    public static final String NAMESPACE = "skysong_items";

    public static final NamespacedKey MAX_CHARGES = named("max_charges");
    public static final NamespacedKey CHARGES = named("charges");
    public static final NamespacedKey CAN_ADD_CHARGES = named("can_add_charges");
    public static final NamespacedKey MAX_ITEM_HP = named("max_item_hp");
    public static final NamespacedKey ITEM_HP = named("item_hp");
    public static final NamespacedKey VERSION = named("version");
    public static final NamespacedKey LORE = named("lore");
    public static final NamespacedKey NAME = named("name");
    public static final NamespacedKey DELETED_LINES = named("deleted_lines");
    public static final NamespacedKey TRAITS = named("traits");
    /**
     * Where items older than item version 1.2 store their traits. Still read when an
     * item has no {@link #TRAITS} entry, and moved to it by {@code /si update}.
     */
    public static final NamespacedKey LEGACY_TRAITS = named("properties");
    public static final NamespacedKey PERMISSION = named("permission");
    public static final NamespacedKey SHIFT_RIGHT_CLICKABLE = named("is_shift_rightclickable");
    public static final NamespacedKey MATERIAL_ID = named("material_id");
    public static final NamespacedKey ON_CONSUMPTION = named("on_consumption");
    public static final NamespacedKey DYE_COLOR = named("dye_color");
    public static final NamespacedKey DISABLED = named("is_disabled");

    public static final NamespacedKey BOUND_BOOK = named("bound_book");
    public static final NamespacedKey RIGHT_CLICKABLE = named("is_right_clickable");
    public static final NamespacedKey DM_ONLY = named("dm_only");

    /** The item's timers: changes made to it once their time comes, see {@code ItemTimerStore}. */
    public static final NamespacedKey TIMERS = named("timers");

    /** The lore lines other plugins add to the item, see {@code ExtraLore}. */
    public static final NamespacedKey EXTRA_LORE = named("extra_lore");

    /**
     * The TheBrewingProject id ({@code skysong:<id>}) an item was built for as a brew result,
     * so the result can be swapped for a clean copy of the template once it is taken out.
     */
    public static final NamespacedKey BREWED_FROM = named("brewed_from");

    /** Model key owned by the FurnitureLib plugin, not by this one. */
    public static final NamespacedKey FURNITURE_MODEL = new NamespacedKey("furniturelib", "model");

    // Every key above in this plugin's namespace. Declared after them, as it reads them.
    private static final Set<NamespacedKey> OWN_KEYS = Set.of(MAX_CHARGES, CHARGES, CAN_ADD_CHARGES,
            MAX_ITEM_HP, ITEM_HP, VERSION, LORE,
            NAME, DELETED_LINES, TRAITS, LEGACY_TRAITS, PERMISSION, SHIFT_RIGHT_CLICKABLE, MATERIAL_ID, ON_CONSUMPTION, DYE_COLOR,
            DISABLED, BOUND_BOOK, RIGHT_CLICKABLE, DM_ONLY, TIMERS, EXTRA_LORE, BREWED_FROM);

    private ItemKeys() {
    }

    /**
     * Whether the plugin itself stores data under this key name, so other plugins
     * must not register a tag with it.
     */
    public static boolean isReserved(String name) {
        return OWN_KEYS.contains(named(name));
    }

    /**
     * Builds a key in this plugin's namespace, for names that only exist at
     * runtime such as the tags configured in config.yml.
     */
    public static NamespacedKey named(String name) {
        return new NamespacedKey(NAMESPACE, name);
    }
}
