package io.papermc.paper.datacomponent.item.consumable;

import io.papermc.paper.registry.set.RegistryKeySet;
import net.kyori.adventure.key.Key;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/**
 * Makes consume effects for tests. MockBukkit 4.116.3 doesn't provide Paper's
 * {@code ConsumableTypesBridge}, so {@code ConsumeEffect.applyStatusEffects} and the other
 * factories would fail without it. Found through {@code META-INF/services}.
 */
public final class TestConsumableTypesBridge implements ConsumableTypesBridge {
    @Override
    public ConsumeEffect.ApplyStatusEffects applyStatusEffects(List<PotionEffect> effects, float probability) {
        return new Apply(List.copyOf(effects), probability);
    }

    @Override
    public ConsumeEffect.RemoveStatusEffects removeStatusEffects(RegistryKeySet<PotionEffectType> effects) {
        return new Remove(effects);
    }

    @Override
    public ConsumeEffect.ClearAllStatusEffects clearAllStatusEffects() {
        return new ClearAll();
    }

    @Override
    public ConsumeEffect.PlaySound playSoundEffect(Key sound) {
        return new Sound(sound);
    }

    @Override
    public ConsumeEffect.TeleportRandomly teleportRandomlyEffect(float diameter) {
        return new Teleport(diameter);
    }

    private record Apply(List<PotionEffect> effects, float probability) implements ConsumeEffect.ApplyStatusEffects {
    }

    private record Remove(RegistryKeySet<PotionEffectType> removeEffects) implements ConsumeEffect.RemoveStatusEffects {
    }

    private record ClearAll() implements ConsumeEffect.ClearAllStatusEffects {
    }

    private record Sound(Key sound) implements ConsumeEffect.PlaySound {
    }

    private record Teleport(float diameter) implements ConsumeEffect.TeleportRandomly {
    }
}
