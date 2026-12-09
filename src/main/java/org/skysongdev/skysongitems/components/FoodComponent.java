package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;

/**
 * {@code food}: hunger and saturation an item restores, typed as
 * {@code nutrition=4 saturation=2.4 always_eat=false}. Since Minecraft 1.21.2 food only works
 * on an item that is also consumable, so setting it on one that isn't adds a default
 * {@code consumable} too.
 */
public final class FoodComponent extends ValuedComponent<FoodProperties> {
    private static final String NUTRITION = "nutrition";
    private static final String SATURATION = "saturation";
    private static final String ALWAYS_EAT = "always_eat";
    private static final List<String> KEYS = List.of(NUTRITION, SATURATION, ALWAYS_EAT);
    private static final int MAX_NUTRITION = 1000;
    private static final float MAX_SATURATION = 1000;

    public FoodComponent() {
        super("food", DataComponentTypes.FOOD, "nutrition=<whole number> saturation=<number> always_eat=true|false");
    }

    @Override
    public FoodProperties parse(List<String> words) {
        NamedValues values = NamedValues.read(KEYS, words, this::invalid);
        FoodProperties.Builder builder = FoodProperties.food();
        values.wholeNumber(NUTRITION, 0, MAX_NUTRITION, builder::nutrition);
        values.decimal(SATURATION, 0, MAX_SATURATION, builder::saturation);
        values.bool(ALWAYS_EAT, builder::canAlwaysEat);
        return builder.build();
    }

    @Override
    public String describe(FoodProperties value) {
        return NUTRITION + "=" + value.nutrition() + " " + SATURATION + "=" + Values.describe(value.saturation())
                + " " + ALWAYS_EAT + "=" + value.canAlwaysEat();
    }

    @Override
    protected Optional<String> afterSet(ItemStack item) {
        if (item.hasData(DataComponentTypes.CONSUMABLE)) {
            return Optional.empty();
        }
        item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().build());
        return Optional.of("Food only works on consumable items, so a default consumable was added (1.6 seconds, eat).");
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return NamedValues.suggestions(KEYS, typed);
    }
}
