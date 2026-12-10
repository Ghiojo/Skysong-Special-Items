package org.skysongdev.skysongitems.transform;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.testsupport.FakeCraftEngine;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.SkysongItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that a transformation swaps the CraftEngine furniture id with the {@code furniture}
 * part or a whole-item swap, so a pavise can turn into its standing, placeable form and back.
 */
class FurnitureTransformTest extends MockBukkitTest {
    private static final String STANDING_ID = "skysong:primed_pavise_standing";

    private final FakeCraftEngine craftEngine = new FakeCraftEngine().load(STANDING_ID);
    private ItemTransformer transformer;

    @BeforeEach
    void setUp() {
        SkysongItems plugin = loadTestPlugin(craftEngine);
        transformer = new ItemTransformer(TransformationRules::empty, plugin.getTagRegistry(), plugin.getTraitRegistry(),
                ignored -> { }, plugin.getUpdater()::upgrade, plugin::getCraftEngine);
    }

    private static SkysongItem savedForm(String materialId, @Nullable String furnitureId) {
        Map<NamespacedKey, String> tags = Map.of(ItemKeys.MATERIAL_ID, materialId);
        return new SkysongItem("Primed Pavise", new ArrayList<>(List.of("A tall shield", "", "")), "SHIELD", null, "", "",
                tags).withFurnitureId(furnitureId);
    }

    private static ItemStack heldForm(String materialId) {
        ItemStack item = new ItemStack(Material.SHIELD);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, "Primed Pavise");
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        meta.getPersistentDataContainer().set(ItemKeys.MATERIAL_ID, PersistentDataType.STRING, materialId);
        ItemData.from(meta).setLoreSections(List.of("A tall shield", "", ""));
        item.setItemMeta(meta);
        return item;
    }

    private static Transformation rule(SkysongItem target, String targetMaterialId, String... parts) {
        List<ItemPart> parsed = List.of(parts).stream().map(part -> ItemPart.parse(part).orElseThrow()).toList();
        return new Transformation("from", "shield/paintable/" + targetMaterialId, target, targetMaterialId, null, null, parsed);
    }

    @Test
    void theFurniturePartGivesTheNewFormsId() {
        ItemStack result = transformer.transformed(heldForm("pavise"),
                rule(savedForm("pavise_standing", STANDING_ID), "pavise_standing", "name", "furniture"));

        assertEquals(Optional.of(STANDING_ID), craftEngine.idOf(result));
    }

    @Test
    void theFurniturePartRemovesTheIdWhenTheNewFormHasNone() {
        ItemStack held = craftEngine.withId(heldForm("pavise_standing"), STANDING_ID);

        ItemStack result = transformer.transformed(held, rule(savedForm("pavise", null), "pavise", "furniture"));

        assertTrue(craftEngine.idOf(result).isEmpty());
    }

    @Test
    void withoutTheFurniturePartTheHeldIdStays() {
        ItemStack held = craftEngine.withId(heldForm("pavise_standing"), STANDING_ID);

        ItemStack result = transformer.transformed(held, rule(savedForm("pavise", null), "pavise", "name"));

        assertEquals(Optional.of(STANDING_ID), craftEngine.idOf(result));
    }

    @Test
    void aWholeItemSwapTakesTheNewFormsId() {
        ItemStack result = transformer.transformed(heldForm("pavise"), rule(savedForm("pavise_standing", STANDING_ID),
                "pavise_standing"));

        assertEquals(Optional.of(STANDING_ID), craftEngine.idOf(result));
    }
}
