package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * {@code consumable}: makes any item eatable or drinkable, typed as
 * {@code seconds=1.6 animation=eat sound=minecraft:entity.generic.eat particles=true}. Its
 * effects are entries, see {@link ConsumeEffects}.
 */
public final class ConsumableComponent extends EntriesComponent<Consumable, ConsumeEffect> {
    private static final String SECONDS = "seconds";
    private static final String ANIMATION = "animation";
    private static final String SOUND = "sound";
    private static final String PARTICLES = "particles";
    private static final List<String> KEYS = List.of(SECONDS, ANIMATION, SOUND, PARTICLES);
    private static final float MAX_SECONDS = 3600;

    public ConsumableComponent() {
        super("consumable", DataComponentTypes.CONSUMABLE,
                "seconds=<number> animation=<" + String.join("|", animations()) + "> sound=<id> particles=true|false",
                "effects", ConsumeEffects.USAGE);
    }

    private static List<String> animations() {
        return Arrays.stream(ItemUseAnimation.values()).map(animation -> animation.name().toLowerCase(Locale.ROOT)).toList();
    }

    @Override
    public Consumable parse(List<String> words) {
        NamedValues values = NamedValues.read(KEYS, words, this::invalid);
        Consumable.Builder builder = Consumable.consumable();
        values.decimal(SECONDS, 0, MAX_SECONDS, builder::consumeSeconds);
        values.word(ANIMATION, word -> builder.animation(animation(word)));
        values.key(SOUND, builder::sound);
        values.bool(PARTICLES, builder::hasConsumeParticles);
        return builder.build();
    }

    private ItemUseAnimation animation(String word) {
        return Arrays.stream(ItemUseAnimation.values()).filter(animation -> animation.name().equalsIgnoreCase(word))
                .findFirst().orElseThrow(this::invalid);
    }

    @Override
    public String describe(Consumable value) {
        return SECONDS + "=" + Values.describe(value.consumeSeconds())
                + " " + ANIMATION + "=" + value.animation().name().toLowerCase(Locale.ROOT)
                + " " + SOUND + "=" + value.sound().asString()
                + " " + PARTICLES + "=" + value.hasConsumeParticles();
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return NamedValues.suggestions(KEYS, typed);
    }

    @Override
    protected List<ConsumeEffect> entriesOf(Consumable value) {
        return value.consumeEffects();
    }

    @Override
    protected Consumable withEntries(Consumable value, List<ConsumeEffect> entries) {
        return value.toBuilder().effects(entries).build();
    }

    @Override
    protected Consumable defaultValue() {
        return Consumable.consumable().build();
    }

    @Override
    protected ConsumeEffect parseEntry(List<String> words) {
        return ConsumeEffects.parse(words);
    }

    @Override
    protected String describeEntry(ConsumeEffect entry) {
        return ConsumeEffects.describe(entry);
    }

    @Override
    public List<String> entrySuggestions(List<String> typed) {
        return typed.size() <= 1 ? ConsumeEffects.KINDS : List.of();
    }
}
