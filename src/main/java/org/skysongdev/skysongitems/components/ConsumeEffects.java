package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistrySet;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reads and writes the effects of {@code consumable}, one per entry:
 * {@code apply <effect> <seconds> [level] [chance=<0-1>]}, {@code remove <effect...>},
 * {@code clear_all}, {@code teleport <diameter>} and {@code sound <id>}.
 */
final class ConsumeEffects {
    static final String USAGE = "apply <effect> <seconds> [level] [chance=<0-1>] | remove <effect...> | clear_all"
            + " | teleport <diameter> | sound <id>";
    static final List<String> KINDS = List.of("apply", "remove", "clear_all", "teleport", "sound");
    private static final int TICKS_PER_SECOND = 20;
    private static final float MAX_SECONDS = 1_000_000;
    private static final int MAX_LEVEL = 256;
    private static final float MAX_DIAMETER = 1000;
    private static final String CHANCE = "chance=";

    private ConsumeEffects() {
    }

    static ConsumeEffect parse(List<String> words) {
        String kind = words.isEmpty() ? "" : words.get(0).toLowerCase(Locale.ROOT);
        List<String> rest = words.subList(Math.min(1, words.size()), words.size());
        return switch (kind) {
            case "apply" -> apply(rest);
            case "remove" -> remove(rest);
            case "clear_all" -> only(rest, ConsumeEffect.clearAllStatusEffects());
            case "teleport" -> ConsumeEffect.teleportRandomlyEffect(single(rest, word -> Values.decimal(word, 0, MAX_DIAMETER)));
            case "sound" -> ConsumeEffect.playSoundConsumeEffect(single(rest, Values::key));
            default -> throw invalid();
        };
    }

    private static ConsumeEffect apply(List<String> words) {
        if (words.size() < 2 || words.size() > 4) {
            throw invalid();
        }
        PotionEffectType type = effectType(words.get(0));
        float seconds = Values.decimal(words.get(1), 0, MAX_SECONDS).orElseThrow(ConsumeEffects::invalid);
        int level = 1;
        float chance = 1;
        for (String word : words.subList(2, words.size())) {
            if (word.toLowerCase(Locale.ROOT).startsWith(CHANCE)) {
                chance = Values.decimal(word.substring(CHANCE.length()), 0, 1).orElseThrow(ConsumeEffects::invalid);
            } else {
                level = Values.wholeNumber(word, 1, MAX_LEVEL).orElseThrow(ConsumeEffects::invalid);
            }
        }
        PotionEffect effect = new PotionEffect(type, Math.round(seconds * TICKS_PER_SECOND), level - 1);
        return ConsumeEffect.applyStatusEffects(List.of(effect), chance);
    }

    private static ConsumeEffect remove(List<String> words) {
        if (words.isEmpty()) {
            throw invalid();
        }
        List<PotionEffectType> types = words.stream().map(ConsumeEffects::effectType).toList();
        return ConsumeEffect.removeEffects(RegistrySet.keySetFromValues(RegistryKey.MOB_EFFECT, types));
    }

    private static PotionEffectType effectType(String word) {
        PotionEffectType type = Values.key(word).map(key -> Registry.EFFECT.get(new NamespacedKey(key.namespace(), key.value())))
                .orElse(null);
        if (type == null) {
            throw new InvalidComponentValue("consumable: there is no effect called " + word.toLowerCase(Locale.ROOT));
        }
        return type;
    }

    private static <T> T single(List<String> words, Function<String, Optional<T>> read) {
        if (words.size() != 1) {
            throw invalid();
        }
        return read.apply(words.get(0)).orElseThrow(ConsumeEffects::invalid);
    }

    private static ConsumeEffect only(List<String> words, ConsumeEffect effect) {
        if (!words.isEmpty()) {
            throw invalid();
        }
        return effect;
    }

    static String describe(ConsumeEffect effect) {
        if (effect instanceof ConsumeEffect.ApplyStatusEffects apply) {
            String effects = apply.effects().stream().map(ConsumeEffects::describe).collect(Collectors.joining(", "));
            return "apply " + effects + " " + CHANCE + Values.describe(apply.probability());
        }
        if (effect instanceof ConsumeEffect.RemoveStatusEffects remove) {
            return "remove " + remove.removeEffects().values().stream().map(key -> shortId(key.key()))
                    .collect(Collectors.joining(" "));
        }
        if (effect instanceof ConsumeEffect.TeleportRandomly teleport) {
            return "teleport " + Values.describe(teleport.diameter());
        }
        if (effect instanceof ConsumeEffect.PlaySound sound) {
            return "sound " + sound.sound().asString();
        }
        return "clear_all";
    }

    private static String describe(PotionEffect effect) {
        return shortId(effect.getType().getKey()) + " " + Values.describe((float) effect.getDuration() / TICKS_PER_SECOND)
                + " " + (effect.getAmplifier() + 1);
    }

    private static String shortId(Key key) {
        return Key.MINECRAFT_NAMESPACE.equals(key.namespace()) ? key.value() : key.asString();
    }

    private static InvalidComponentValue invalid() {
        return new InvalidComponentValue("A consumable effect is one of: " + USAGE);
    }
}
