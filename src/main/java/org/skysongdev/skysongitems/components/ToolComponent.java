package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Tool;

import java.util.List;

/**
 * {@code tool}: mining speed and durability use, typed as
 * {@code speed=1 damage_per_block=1 creative_destroy=true}. Its rules are entries, see
 * {@link ToolRules}.
 */
public final class ToolComponent extends EntriesComponent<Tool, Tool.Rule> {
    private static final String SPEED = "speed";
    private static final String DAMAGE_PER_BLOCK = "damage_per_block";
    private static final String CREATIVE_DESTROY = "creative_destroy";
    private static final List<String> KEYS = List.of(SPEED, DAMAGE_PER_BLOCK, CREATIVE_DESTROY);
    private static final float MAX_SPEED = 1000;

    public ToolComponent() {
        super("tool", DataComponentTypes.TOOL,
                "speed=<number> damage_per_block=<whole number> creative_destroy=true|false", "rules", ToolRules.USAGE);
    }

    @Override
    public Tool parse(List<String> words) {
        NamedValues values = NamedValues.read(KEYS, words, this::invalid);
        Tool.Builder builder = Tool.tool();
        values.decimal(SPEED, 0, MAX_SPEED, builder::defaultMiningSpeed);
        values.wholeNumber(DAMAGE_PER_BLOCK, 0, Integer.MAX_VALUE, builder::damagePerBlock);
        values.bool(CREATIVE_DESTROY, builder::canDestroyBlocksInCreative);
        return builder.build();
    }

    @Override
    public String describe(Tool value) {
        return SPEED + "=" + Values.describe(value.defaultMiningSpeed()) + " " + DAMAGE_PER_BLOCK + "="
                + value.damagePerBlock() + " " + CREATIVE_DESTROY + "=" + value.canDestroyBlocksInCreative();
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return NamedValues.suggestions(KEYS, typed);
    }

    @Override
    protected List<Tool.Rule> entriesOf(Tool value) {
        return value.rules();
    }

    @Override
    protected Tool withEntries(Tool value, List<Tool.Rule> entries) {
        return Tool.tool().defaultMiningSpeed(value.defaultMiningSpeed()).damagePerBlock(value.damagePerBlock())
                .canDestroyBlocksInCreative(value.canDestroyBlocksInCreative()).addRules(entries).build();
    }

    @Override
    protected Tool defaultValue() {
        return Tool.tool().build();
    }

    @Override
    protected Tool.Rule parseEntry(List<String> words) {
        return ToolRules.parse(words);
    }

    @Override
    protected String describeEntry(Tool.Rule entry) {
        return ToolRules.describe(entry);
    }

    @Override
    public List<String> entrySuggestions(List<String> typed) {
        return List.of("speed=", "drops=");
    }
}
