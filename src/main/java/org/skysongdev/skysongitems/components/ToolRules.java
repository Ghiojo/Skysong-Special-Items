package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.item.Tool;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.set.RegistrySet;
import io.papermc.paper.registry.tag.Tag;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.util.TriState;
import org.bukkit.Registry;
import org.bukkit.block.BlockType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Reads and writes the rules of {@code tool}, one per entry: one block tag ({@code #id}) or
 * one or more block ids, then optionally {@code speed=<number>} and {@code drops=true|false}.
 * The first rule that matches a block decides.
 */
final class ToolRules {
    static final String USAGE = "#<block tag> or <block...>, then optionally speed=<number> drops=true|false";
    private static final String SPEED = "speed=";
    private static final String DROPS = "drops=";
    private static final float MAX_SPEED = 1000;

    private ToolRules() {
    }

    static Tool.Rule parse(List<String> words) {
        List<String> blockWords = new ArrayList<>();
        Float speed = null;
        TriState drops = TriState.NOT_SET;
        for (String word : words) {
            String lower = word.toLowerCase(Locale.ROOT);
            if (lower.startsWith(SPEED)) {
                speed = Values.decimal(lower.substring(SPEED.length()), 0, MAX_SPEED).orElseThrow(ToolRules::invalid);
            } else if (lower.startsWith(DROPS)) {
                drops = TriState.byBoolean(Values.bool(lower.substring(DROPS.length())).orElseThrow(ToolRules::invalid));
            } else {
                blockWords.add(lower);
            }
        }
        return Tool.rule(blocks(blockWords), speed, drops);
    }

    private static RegistryKeySet<BlockType> blocks(List<String> words) {
        if (words.isEmpty()) {
            throw invalid();
        }
        Registry<BlockType> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.BLOCK);
        if (words.get(0).startsWith("#")) {
            return tag(registry, words);
        }
        List<TypedKey<BlockType>> keys = words.stream().map(word -> blockKey(registry, word)).toList();
        return RegistrySet.keySet(RegistryKey.BLOCK, keys);
    }

    private static Tag<BlockType> tag(Registry<BlockType> registry, List<String> words) {
        Key key = Values.key(words.get(0).substring(1)).orElseThrow(ToolRules::invalid);
        TagKey<BlockType> tagKey = TagKey.create(RegistryKey.BLOCK, key);
        if (words.size() > 1 || !registry.hasTag(tagKey)) {
            throw new InvalidComponentValue("tool: a rule takes one block tag on its own; there is no tag " + words.get(0)
                    + " or other blocks were typed with it");
        }
        return registry.getTag(tagKey);
    }

    private static TypedKey<BlockType> blockKey(Registry<BlockType> registry, String word) {
        Key key = Values.key(word).orElseThrow(ToolRules::invalid);
        if (registry.get(key) == null) {
            throw new InvalidComponentValue("tool: there is no block called " + word);
        }
        return TypedKey.create(RegistryKey.BLOCK, key);
    }

    static String describe(Tool.Rule rule) {
        String blocks = rule.blocks() instanceof Tag<BlockType> tag
                ? "#" + tag.tagKey().key().asString()
                : rule.blocks().values().stream().map(key -> key.key().value()).collect(Collectors.joining(" "));
        String speed = rule.speed() == null ? "" : " " + SPEED + Values.describe(rule.speed());
        String drops = TriState.NOT_SET.equals(rule.correctForDrops()) ? "" : " " + DROPS + rule.correctForDrops().toBoolean();
        return blocks + speed + drops;
    }

    private static InvalidComponentValue invalid() {
        return new InvalidComponentValue("A tool rule is " + USAGE);
    }
}
