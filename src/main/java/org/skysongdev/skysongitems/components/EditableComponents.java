package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.inventory.ItemRarity;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** The vanilla item components {@code /si component} and the API can edit, by id. */
public final class EditableComponents {
    private static final int MAX_STACK_SIZE = 99;

    private final Map<String, EditableComponent<?>> byId = new LinkedHashMap<>();

    private EditableComponents(List<EditableComponent<?>> components) {
        components.forEach(component -> byId.put(component.name(), component));
    }

    /** Every component SkysongItems can edit. */
    public static EditableComponents builtIn() {
        return new EditableComponents(List.of(
                new WholeNumberComponent("max_stack_size", DataComponentTypes.MAX_STACK_SIZE, 1, MAX_STACK_SIZE),
                new SwingAnimationComponent(),
                new TooltipDisplayComponent(),
                new WordComponent<>("rarity", DataComponentTypes.RARITY, rarities()),
                new WordComponent<>("enchantment_glint_override", DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE,
                        orderedMap("true", Boolean.TRUE, "false", Boolean.FALSE)),
                new KeyComponent("tooltip_style", DataComponentTypes.TOOLTIP_STYLE),
                new FlagComponent("unbreakable", DataComponentTypes.UNBREAKABLE),
                new FlagComponent("glider", DataComponentTypes.GLIDER),
                new FlagComponent("intangible_projectile", DataComponentTypes.INTANGIBLE_PROJECTILE),
                new UseCooldownComponent(),
                new DecimalComponent("minimum_attack_charge", DataComponentTypes.MINIMUM_ATTACK_CHARGE, 0, 1),
                new DamageTypeComponent(),
                new UseEffectsComponent(),
                new AttackRangeComponent(),
                new WeaponComponent(),
                new WholeNumberComponent("max_damage", DataComponentTypes.MAX_DAMAGE, 1, Integer.MAX_VALUE),
                new WholeNumberComponent("damage", DataComponentTypes.DAMAGE, 0, Integer.MAX_VALUE),
                new WholeNumberComponent("repair_cost", DataComponentTypes.REPAIR_COST, 0, Integer.MAX_VALUE),
                new EnchantableComponent(),
                new ConsumableComponent(),
                new FoodComponent(),
                new EquippableComponent(),
                new ToolComponent()));
    }

    private static Map<String, ItemRarity> rarities() {
        Map<String, ItemRarity> rarities = new LinkedHashMap<>();
        for (ItemRarity rarity : ItemRarity.values()) {
            rarities.put(rarity.name().toLowerCase(Locale.ROOT), rarity);
        }
        return rarities;
    }

    private static <T> Map<String, T> orderedMap(String firstWord, T first, String secondWord, T second) {
        Map<String, T> map = new LinkedHashMap<>();
        map.put(firstWord, first);
        map.put(secondWord, second);
        return map;
    }

    /** The component with this id, ignoring case. */
    public Optional<EditableComponent<?>> find(String id) {
        return Optional.ofNullable(byId.get(id.toLowerCase(Locale.ROOT)));
    }

    /** Every component, in the order {@code /si component list} shows them. */
    public Collection<EditableComponent<?>> all() {
        return byId.values();
    }

    /** The ids of every component, in the same order. */
    public List<String> ids() {
        return List.copyOf(byId.keySet());
    }
}
