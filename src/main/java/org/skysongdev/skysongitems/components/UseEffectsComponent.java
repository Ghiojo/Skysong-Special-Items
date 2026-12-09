package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseEffects;

import java.util.List;
import java.util.Set;

/**
 * {@code use_effects}: how the player moves while using the item, typed as named values such as
 * {@code can_sprint=true speed=0.5 vibrations=false}.
 */
public final class UseEffectsComponent extends ValuedComponent<UseEffects> {
    private static final String CAN_SPRINT = "can_sprint";
    private static final String SPEED = "speed";
    private static final String VIBRATIONS = "vibrations";
    private static final List<String> KEYS = List.of(CAN_SPRINT, SPEED, VIBRATIONS);

    public UseEffectsComponent() {
        super("use_effects", DataComponentTypes.USE_EFFECTS, "can_sprint=true|false speed=<0-1> vibrations=true|false");
    }

    @Override
    public UseEffects parse(List<String> words) {
        NamedValues values = NamedValues.read(words, Set.copyOf(KEYS), this::invalid);
        UseEffects.Builder builder = UseEffects.useEffects();
        values.bool(CAN_SPRINT, builder::canSprint);
        values.decimal(SPEED, 0, 1, builder::speedMultiplier);
        values.bool(VIBRATIONS, builder::interactVibrations);
        return builder.build();
    }

    @Override
    public String describe(UseEffects value) {
        return CAN_SPRINT + "=" + value.canSprint() + " " + SPEED + "=" + Values.describe(value.speedMultiplier())
                + " " + VIBRATIONS + "=" + value.interactVibrations();
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return NamedValues.suggestions(KEYS, typed);
    }
}
