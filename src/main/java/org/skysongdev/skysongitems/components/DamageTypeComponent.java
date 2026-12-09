package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.damage.DamageType;

import java.util.List;

/** {@code damage_type}: the damage type the item deals on hit, such as {@code minecraft:magic}. */
public final class DamageTypeComponent extends ValuedComponent<DamageType> {
    public DamageTypeComponent() {
        super("damage_type", DataComponentTypes.DAMAGE_TYPE, "a damage type id such as minecraft:magic");
    }

    @Override
    public DamageType parse(List<String> words) {
        if (words.size() != 1) {
            throw invalid();
        }
        DamageType type = Values.key(words.get(0))
                .map(RegistryAccess.registryAccess().getRegistry(RegistryKey.DAMAGE_TYPE)::get).orElse(null);
        if (type == null) {
            throw invalid();
        }
        return type;
    }

    @Override
    public String describe(DamageType value) {
        return value.getKey().asString();
    }
}
