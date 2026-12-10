package org.skysongdev.skysongitems.transform;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.TagType;
import org.skysongdev.skysongitems.api.TransformResult;
import org.skysongdev.skysongitems.api.event.ItemTransformEvent;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.timer.ItemTimer;
import org.skysongdev.skysongitems.timer.ItemTimerStore;
import org.skysongdev.skysongitems.timer.TimerContext;
import org.skysongdev.skysongitems.timer.TimerOrigin;
import org.skysongdev.skysongitems.timer.TimerTemplate;
import org.skysongdev.skysongitems.timer.action.TransformTimerAction;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.Trait;
import org.skysongdev.skysongitems.utils.SkysongItem;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.inventory.ItemRarity;
import org.skysongdev.skysongitems.components.EditableComponent;
import org.skysongdev.skysongitems.components.SavedComponents;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests turning a held item into its next form. The bundled config.yml defines the int
 * tags arcrot and fictis.
 */
class ItemTransformerTest extends MockBukkitTest {
    private static final NamespacedKey ARCROT = ItemKeys.named("arcrot");
    private static final NamespacedKey FICTIS = ItemKeys.named("fictis");
    private static final NamespacedKey RANDOM_ID = ItemKeys.named("random_id");
    private static final NamespacedKey BROKEN = ItemKeys.named("broken");
    private static final NamespacedKey WEAR = ItemKeys.named("wear");
    private static final NamespacedKey RUST = ItemKeys.named("rust");

    private SkysongItems plugin;
    private PlayerMock player;
    private final List<Player> synced = new ArrayList<>();
    private TransformationRules rules;
    private ItemTransformer transformer;

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
        player = server.addPlayer();
        rules = rulesFor(rule("day_blade", form("Night Blade", "night_blade", Map.of(ARCROT, "3"))),
                rule("night_blade", form("Day Blade", "day_blade", Map.of(FICTIS, "1"))));
        transformer = new ItemTransformer(() -> rules, plugin.getTagRegistry(), plugin.getTraitRegistry(), synced::add,
                plugin.getUpdater()::upgrade, plugin::getCraftEngine);
    }

    private static SkysongItem form(String name, String materialId, Map<NamespacedKey, String> tags) {
        Map<NamespacedKey, String> withId = new LinkedHashMap<>(tags);
        withId.put(ItemKeys.MATERIAL_ID, materialId);
        return new SkysongItem(name, new ArrayList<>(List.of(name + " physical", "functional", "skill")),
                "IRON_SWORD", null, "", "", withId);
    }

    private static Transformation rule(String fromId, SkysongItem target) {
        String targetId = target.getTagValues().get(ItemKeys.MATERIAL_ID);
        return new Transformation(fromId, "weapons/" + targetId, target, targetId, null, null);
    }

    private static TransformationRules rulesFor(Transformation... all) {
        Map<String, Transformation> byFromId = new LinkedHashMap<>();
        for (Transformation rule : all) {
            byFromId.put(rule.fromId(), rule);
        }
        return new TransformationRules(byFromId, List.of());
    }

    /** A day blade as a player would hold it. */
    private static ItemStack dayBlade() {
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer data = meta.getPersistentDataContainer();
        data.set(ItemKeys.NAME, PersistentDataType.STRING, "Day Blade");
        data.set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        data.set(ItemKeys.MATERIAL_ID, PersistentDataType.STRING, "day_blade");
        data.set(FICTIS, PersistentDataType.INTEGER, 1);
        ItemData.from(meta).setLoreSections(List.of("Day Blade physical", "functional", "skill"));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack held() {
        return player.getInventory().getItemInMainHand();
    }

    private static <C> C read(ItemStack item, NamespacedKey key, PersistentDataType<?, C> type) {
        return item.getPersistentDataContainer().get(key, type);
    }

    private static ItemStack edited(ItemStack item, Consumer<ItemMeta> edit) {
        ItemMeta meta = item.getItemMeta();
        edit.accept(meta);
        item.setItemMeta(meta);
        return item;
    }

    private static final ItemTimer EVERY_12H = new ItemTimer("real", 1000, "transform", null, null, "12h", "12h");
    private static final ItemTimer HONED_ENDS = new ItemTimer("real", 2000, "remove_trait", "honed", null, "24h", null);

    @Test
    void onlyTransformTimersCarryOverToTheNewForm() {
        ItemStack blade = dayBlade();
        ItemTimerStore.write(blade, List.of(EVERY_12H, HONED_ENDS));
        player.getInventory().setItemInMainHand(blade);

        transformer.transform(player);

        assertEquals(List.of(EVERY_12H), ItemTimerStore.read(held().getPersistentDataContainer()));
    }

    @Test
    void aTransformTimerMovesTheItemOnAsManyFormsAsItCameDueRoundItsCycle() {
        TransformTimerAction action = new TransformTimerAction(transformer, plugin.getTimerClocks());
        TimerContext noHolder = new TimerContext(plugin.getItemEditor(), null);

        ItemStack threeTimes = action.apply(noHolder, dayBlade(), EVERY_12H, 3);
        ItemStack fourTimes = action.apply(noHolder, dayBlade(), EVERY_12H, 4);

        assertEquals("night_blade", read(threeTimes, ItemKeys.MATERIAL_ID, PersistentDataType.STRING));
        assertEquals("day_blade", read(fourTimes, ItemKeys.MATERIAL_ID, PersistentDataType.STRING));
        assertEquals(ItemEditor.Result.DONE, action.check(plugin.getItemEditor(), dayBlade(), EVERY_12H));
        assertEquals(ItemEditor.Result.NO_TRANSFORMATION,
                action.check(plugin.getItemEditor(), new ItemStack(Material.STONE), EVERY_12H));
    }

    @Test
    void theNewFormStartsItsSavedTimersFromWhenTheTransformationWasDueInsteadOfCarryingTheOldOne() {
        Map<NamespacedKey, String> tags = Map.of(ItemKeys.MATERIAL_ID, "night_blade");
        SkysongItem nightWithTimer = new SkysongItem("Night Blade", new ArrayList<>(List.of("physical", "functional", "skill")),
                "IRON_SWORD", null, "", "", tags)
                .withTimers(List.of(new TimerTemplate("real", "transform", null, null, "12h", true)));
        rules = rulesFor(rule("day_blade", nightWithTimer));
        ItemStack blade = dayBlade();
        ItemTimerStore.write(blade, List.of(EVERY_12H));

        ItemStack night = transformer.transformed(blade, rules.find("day_blade").orElseThrow(), new TimerOrigin("real", 5_000));

        assertEquals(List.of(new ItemTimer("real", 5_000 + 12 * 3_600_000L, "transform", null, null, "12h", "12h")),
                ItemTimerStore.read(night.getPersistentDataContainer()));
    }

    @Test
    void aCancelledTransformEventStopsATimedTransformationOfAHeldItem() {
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            void cancel(ItemTransformEvent event) {
                event.setCancelled(true);
            }
        }, plugin);

        ItemStack after = new TransformTimerAction(transformer, plugin.getTimerClocks())
                .apply(new TimerContext(plugin.getItemEditor(), player), dayBlade(), EVERY_12H, 1);

        assertEquals("day_blade", read(after, ItemKeys.MATERIAL_ID, PersistentDataType.STRING));
    }

    @Test
    void anItemCyclesThroughItsFormsAndTheNewFormsTagsReplaceTheOldOnes() {
        player.getInventory().setItemInMainHand(dayBlade());

        assertEquals(TransformResult.TRANSFORMED, transformer.transform(player));
        assertEquals("night_blade", read(held(), ItemKeys.MATERIAL_ID, PersistentDataType.STRING));
        assertEquals("Night Blade", read(held(), ItemKeys.NAME, PersistentDataType.STRING));
        assertEquals(3, read(held(), ARCROT, PersistentDataType.INTEGER));
        assertFalse(held().getPersistentDataContainer().has(FICTIS), "the night form has no fictis");
        assertEquals(List.of(player), synced, "permission items are resynced after the change");

        assertEquals(TransformResult.TRANSFORMED, transformer.transform(player));
        assertEquals("day_blade", read(held(), ItemKeys.MATERIAL_ID, PersistentDataType.STRING));
        assertFalse(held().getPersistentDataContainer().has(ARCROT));
    }

    @Test
    void chargesAreKeptButNeverAboveTheNewFormsMaximum() {
        SkysongItem night = form("Night Blade", "night_blade", Map.of(ItemKeys.MAX_CHARGES, "5", ItemKeys.CHARGES, "5"));
        Transformation rule = rule("day_blade", night);
        ItemStack spent = edited(dayBlade(), meta -> meta.getPersistentDataContainer().set(ItemKeys.CHARGES, PersistentDataType.INTEGER, 2));
        ItemStack full = edited(dayBlade(), meta -> meta.getPersistentDataContainer().set(ItemKeys.CHARGES, PersistentDataType.INTEGER, 9));
        ItemStack none = dayBlade();

        assertEquals(2, read(transformer.transformed(spent, rule), ItemKeys.CHARGES, PersistentDataType.INTEGER));
        assertEquals(5, read(transformer.transformed(full, rule), ItemKeys.CHARGES, PersistentDataType.INTEGER));
        assertEquals(5, read(transformer.transformed(none, rule), ItemKeys.CHARGES, PersistentDataType.INTEGER),
                "an item without charges gets the new form's");
    }

    @Test
    void hpIsKeptButNeverAboveTheNewFormsMaximum() {
        SkysongItem night = form("Night Blade", "night_blade", Map.of(ItemKeys.MAX_ITEM_HP, "10", ItemKeys.ITEM_HP, "10"));
        Transformation rule = rule("day_blade", night);
        ItemStack damaged = edited(dayBlade(), meta -> meta.getPersistentDataContainer().set(ItemKeys.ITEM_HP, PersistentDataType.INTEGER, 3));
        ItemStack sturdy = edited(dayBlade(), meta -> meta.getPersistentDataContainer().set(ItemKeys.ITEM_HP, PersistentDataType.INTEGER, 15));

        assertEquals(3, read(transformer.transformed(damaged, rule), ItemKeys.ITEM_HP, PersistentDataType.INTEGER),
                "transforming never repairs an item");
        assertEquals(10, read(transformer.transformed(sturdy, rule), ItemKeys.ITEM_HP, PersistentDataType.INTEGER));
    }

    @Test
    void aFormWithoutChargesDropsThem() {
        ItemStack charged = edited(dayBlade(), meta -> meta.getPersistentDataContainer().set(ItemKeys.CHARGES, PersistentDataType.INTEGER, 2));

        ItemStack night = transformer.transformed(charged, rules.find("day_blade").orElseThrow());

        assertNull(read(night, ItemKeys.CHARGES, PersistentDataType.INTEGER));
    }

    @Test
    void stackSizeDamageAndTheBoundBookCarryOver() {
        ItemStack worn = edited(dayBlade(), meta -> {
            ((Damageable) meta).setDamage(40);
            meta.getPersistentDataContainer().set(ItemKeys.BOUND_BOOK, PersistentDataType.INTEGER, 12);
            meta.getPersistentDataContainer().set(ItemKeys.RIGHT_CLICKABLE, PersistentDataType.BOOLEAN, true);
        });
        worn.setAmount(3);

        ItemStack night = transformer.transformed(worn, rules.find("day_blade").orElseThrow());

        assertEquals(3, night.getAmount());
        assertEquals(40, ((Damageable) night.getItemMeta()).getDamage());
        assertEquals(12, read(night, ItemKeys.BOUND_BOOK, PersistentDataType.INTEGER));
        assertEquals(true, read(night, ItemKeys.RIGHT_CLICKABLE, PersistentDataType.BOOLEAN));
        assertEquals("day_blade", read(worn, ItemKeys.MATERIAL_ID, PersistentDataType.STRING), "the held item itself is not changed");
    }

    @Test
    void tagsOtherPluginsOwnAreDroppedWhenTheNewFormLacksThem() {
        plugin.getTagRegistry().register(RANDOM_ID, TagType.STRING, "SkysongCrafting");
        ItemStack crafted = edited(dayBlade(), meta -> meta.getPersistentDataContainer().set(RANDOM_ID, PersistentDataType.STRING, "a1b2"));

        ItemStack night = transformer.transformed(crafted, rules.find("day_blade").orElseThrow());

        assertFalse(night.getPersistentDataContainer().has(RANDOM_ID), "a transform is full, whoever owns the tag");
    }

    @Test
    void keptTagsStayWithTheHeldItemsValueEvenWhenTheNewFormSetsThem() {
        plugin.getTagRegistry().register(BROKEN, TagType.BOOL, "SkysongNPCs", true);
        plugin.getTagRegistry().register(WEAR, TagType.INT, "SkysongNPCs", true);
        rules = rulesFor(rule("day_blade", form("Night Blade", "night_blade", Map.of(WEAR, "0"))));
        ItemStack worn = edited(dayBlade(), meta -> {
            meta.getPersistentDataContainer().set(BROKEN, PersistentDataType.BOOLEAN, true);
            meta.getPersistentDataContainer().set(WEAR, PersistentDataType.INTEGER, 5);
        });

        ItemStack night = transformer.transformed(worn, rules.find("day_blade").orElseThrow());

        assertEquals(true, read(night, BROKEN, PersistentDataType.BOOLEAN));
        assertEquals(5, read(night, WEAR, PersistentDataType.INTEGER));
    }

    @Test
    void aKeptTraitStaysWithTheTagsItReferences() {
        plugin.getTagRegistry().register(RUST, TagType.INT, "SkysongNPCs");
        Trait rusty = new Trait("rusty", "Other", "PAPER", "Rusty", "");
        rusty.setValueTags(List.of("rust"));
        rusty.setKeptOnTransform(true);
        plugin.getTraitRegistry().register(rusty, "SkysongNPCs");
        ItemStack rusted = edited(dayBlade(), meta -> {
            ItemData.from(meta).setTraits(List.of("rusty"));
            meta.getPersistentDataContainer().set(RUST, PersistentDataType.INTEGER, 2);
        });

        ItemStack night = transformer.transformed(rusted, rules.find("day_blade").orElseThrow());

        assertEquals(List.of("rusty"), ItemData.from(night.getItemMeta()).getTraits());
        assertEquals(2, read(night, RUST, PersistentDataType.INTEGER));
    }

    @Test
    void aRulesKeepListKeepsTagsNotMarkedToBeKept() {
        SkysongItem night = form("Night Blade", "night_blade", Map.of());
        Transformation keepsFictis = new Transformation("day_blade", "weapons/night_blade", night, "night_blade",
                null, null, new TransformScope(List.of(), List.of("Fictis")));

        ItemStack result = transformer.transformed(dayBlade(), keepsFictis);

        assertEquals(1, read(result, FICTIS, PersistentDataType.INTEGER));
    }

    private Transformation keepingComponents(List<ItemPart> parts, String... ids) {
        SkysongItem night = form("Night Blade", "night_blade", Map.of());
        night = night.withComponents(new SavedComponents(Map.of("max_stack_size", "4", "rarity", "epic"), Map.of(), List.of()));
        List<EditableComponent<?>> kept = Arrays.stream(ids)
                .<EditableComponent<?>>map(id -> plugin.getComponentEditor().component(id)).toList();
        return new Transformation("day_blade", "weapons/night_blade", night, "night_blade", null, null,
                new TransformScope(parts, List.of(), kept));
    }

    @Test
    void keptComponentsStayAsTheHeldItemHasThemAndTheRestComeFromTheNewForm() {
        ItemStack day = dayBlade();
        plugin.getComponentEditor().set(day, "max_stack_size", List.of("16"));

        ItemStack night = transformer.transformed(day, keepingComponents(List.of(), "max_stack_size"));

        assertEquals(16, night.getData(DataComponentTypes.MAX_STACK_SIZE));
        assertEquals(ItemRarity.EPIC, night.getData(DataComponentTypes.RARITY));
    }

    @Test
    void aKeptComponentTheHeldItemLacksStaysOff() {
        ItemStack night = transformer.transformed(dayBlade(), keepingComponents(List.of(), "rarity"));

        assertFalse(night.hasData(DataComponentTypes.RARITY));
    }

    @Test
    void aRuleCopyingPartsAlsoKeepsComponents() {
        ItemStack day = dayBlade();
        plugin.getComponentEditor().set(day, "unbreakable", List.of());

        ItemStack night = transformer.transformed(day, keepingComponents(List.of(ItemPart.parse("name").orElseThrow()),
                "unbreakable"));

        assertTrue(night.hasData(DataComponentTypes.UNBREAKABLE));
    }

    @Test
    void aFormWithoutARuleIsLeftAsItIs() {
        ItemStack plain = new ItemStack(Material.STONE);
        player.getInventory().setItemInMainHand(plain);

        assertEquals(TransformResult.NO_TRANSFORMATION, transformer.transform(player));
        assertEquals(plain, held());
        assertTrue(synced.isEmpty());
    }

    @Test
    void anEmptyHandHasNothingToTransform() {
        assertEquals(TransformResult.NOT_HOLDING, transformer.transform(player));
    }

    @Test
    void aRulesPermissionIsRequired() {
        Transformation guarded = new Transformation("day_blade", "weapons/night_blade",
                form("Night Blade", "night_blade", Map.of()), "night_blade", "skysong.transform.blade", null);
        rules = rulesFor(guarded);
        ItemStack day = dayBlade();
        player.getInventory().setItemInMainHand(day);

        assertEquals(TransformResult.NO_PERMISSION, transformer.transform(player));
        assertEquals(day, held());

        player.addAttachment(plugin, "skysong.transform.blade", true);
        assertEquals(TransformResult.TRANSFORMED, transformer.transform(player));
        assertSame(player, synced.get(0));
    }
}
