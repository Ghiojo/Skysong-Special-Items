package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SwingAnimation;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** {@code swing_animation}: the arm swing when attacking, typed as {@code stab} or {@code stab 8} (ticks). */
public final class SwingAnimationComponent extends ValuedComponent<SwingAnimation> {
    private static final int MAX_TICKS = 1200;

    public SwingAnimationComponent() {
        super("swing_animation", DataComponentTypes.SWING_ANIMATION, "none / whack / stab, then optionally a duration in ticks");
    }

    @Override
    public SwingAnimation parse(List<String> words) {
        if (words.isEmpty() || words.size() > 2) {
            throw invalid();
        }
        SwingAnimation.Builder builder = SwingAnimation.swingAnimation().type(animation(words.get(0)));
        if (words.size() == 2) {
            builder.duration(Values.wholeNumber(words.get(1), 1, MAX_TICKS).orElseThrow(this::invalid));
        }
        return builder.build();
    }

    private SwingAnimation.Animation animation(String word) {
        return Arrays.stream(SwingAnimation.Animation.values())
                .filter(animation -> animation.name().equalsIgnoreCase(word))
                .findFirst().orElseThrow(this::invalid);
    }

    @Override
    public String describe(SwingAnimation value) {
        return value.type().name().toLowerCase(Locale.ROOT) + " " + value.duration();
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return typed.size() <= 1 ? List.of("none", "whack", "stab") : List.of();
    }
}
