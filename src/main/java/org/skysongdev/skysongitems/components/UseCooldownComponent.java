package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;

import java.util.List;

/** {@code use_cooldown}: seconds before the item can be used again, and optionally a shared cooldown group. */
public final class UseCooldownComponent extends ValuedComponent<UseCooldown> {
    private static final float MIN_SECONDS = 0.05f;
    private static final float MAX_SECONDS = 3600f;

    public UseCooldownComponent() {
        super("use_cooldown", DataComponentTypes.USE_COOLDOWN, "seconds from 0.05 to 3600, then optionally a group id");
    }

    @Override
    public UseCooldown parse(List<String> words) {
        if (words.isEmpty() || words.size() > 2) {
            throw invalid();
        }
        float seconds = Values.decimal(words.get(0), MIN_SECONDS, MAX_SECONDS).orElseThrow(this::invalid);
        UseCooldown.Builder builder = UseCooldown.useCooldown(seconds);
        if (words.size() == 2) {
            builder.cooldownGroup(Values.key(words.get(1)).orElseThrow(this::invalid));
        }
        return builder.build();
    }

    @Override
    public String describe(UseCooldown value) {
        String seconds = Values.describe(value.seconds());
        return value.cooldownGroup() == null ? seconds : seconds + " " + value.cooldownGroup().asString();
    }
}
