package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.AttackRange;

import java.util.List;
import java.util.Set;

/**
 * {@code attack_range}: the item's reach in blocks, typed as named values such as
 * {@code min=0 max=4 margin=0.3 mob_factor=1}; {@code creative_min} and {@code creative_max}
 * set the reach in creative mode.
 */
public final class AttackRangeComponent extends ValuedComponent<AttackRange> {
    private static final float MAX_REACH = 64;
    private static final String MIN = "min";
    private static final String MAX = "max";
    private static final String CREATIVE_MIN = "creative_min";
    private static final String CREATIVE_MAX = "creative_max";
    private static final String MARGIN = "margin";
    private static final String MOB_FACTOR = "mob_factor";
    private static final List<String> KEYS = List.of(MIN, MAX, CREATIVE_MIN, CREATIVE_MAX, MARGIN, MOB_FACTOR);

    public AttackRangeComponent() {
        super("attack_range", DataComponentTypes.ATTACK_RANGE,
                "min= max= creative_min= creative_max= (blocks, 0-64) margin=<0-1> mob_factor=<0-2>");
    }

    @Override
    public AttackRange parse(List<String> words) {
        NamedValues values = NamedValues.read(words, Set.copyOf(KEYS), this::invalid);
        AttackRange.Builder builder = AttackRange.attackRange();
        values.decimal(MIN, 0, MAX_REACH, builder::minReach);
        values.decimal(MAX, 0, MAX_REACH, builder::maxReach);
        values.decimal(CREATIVE_MIN, 0, MAX_REACH, builder::minCreativeReach);
        values.decimal(CREATIVE_MAX, 0, MAX_REACH, builder::maxCreativeReach);
        values.decimal(MARGIN, 0, 1, builder::hitboxMargin);
        values.decimal(MOB_FACTOR, 0, 2, builder::mobFactor);
        return builder.build();
    }

    @Override
    public String describe(AttackRange value) {
        return MIN + "=" + Values.describe(value.minReach()) + " " + MAX + "=" + Values.describe(value.maxReach())
                + " " + CREATIVE_MIN + "=" + Values.describe(value.minCreativeReach())
                + " " + CREATIVE_MAX + "=" + Values.describe(value.maxCreativeReach())
                + " " + MARGIN + "=" + Values.describe(value.hitboxMargin())
                + " " + MOB_FACTOR + "=" + Values.describe(value.mobFactor());
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return NamedValues.suggestions(KEYS, typed);
    }
}
