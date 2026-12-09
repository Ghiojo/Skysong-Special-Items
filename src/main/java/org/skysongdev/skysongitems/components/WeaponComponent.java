package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Weapon;

import java.util.List;
import java.util.Set;

/**
 * {@code weapon}: durability the item loses per hit and how long a hit disables a shield, typed
 * as {@code damage_per_attack=1 disable_blocking=0} (seconds).
 */
public final class WeaponComponent extends ValuedComponent<Weapon> {
    private static final String DAMAGE_PER_ATTACK = "damage_per_attack";
    private static final String DISABLE_BLOCKING = "disable_blocking";
    private static final List<String> KEYS = List.of(DAMAGE_PER_ATTACK, DISABLE_BLOCKING);
    private static final float MAX_DISABLE_SECONDS = 3600;

    public WeaponComponent() {
        super("weapon", DataComponentTypes.WEAPON, "damage_per_attack=<whole number> disable_blocking=<seconds>");
    }

    @Override
    public Weapon parse(List<String> words) {
        NamedValues values = NamedValues.read(words, Set.copyOf(KEYS), this::invalid);
        Weapon.Builder builder = Weapon.weapon();
        values.wholeNumber(DAMAGE_PER_ATTACK, 0, Integer.MAX_VALUE, builder::itemDamagePerAttack);
        values.decimal(DISABLE_BLOCKING, 0, MAX_DISABLE_SECONDS, builder::disableBlockingForSeconds);
        return builder.build();
    }

    @Override
    public String describe(Weapon value) {
        return DAMAGE_PER_ATTACK + "=" + value.itemDamagePerAttack()
                + " " + DISABLE_BLOCKING + "=" + Values.describe(value.disableBlockingForSeconds());
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return NamedValues.suggestions(KEYS, typed);
    }
}
