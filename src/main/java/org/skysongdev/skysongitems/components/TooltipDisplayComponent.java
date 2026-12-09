package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Registry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * {@code tooltip_display}: hides the whole tooltip ({@code hide}) or the lines of chosen
 * components, typed by their ids, such as {@code attribute_modifiers enchantments}.
 */
public final class TooltipDisplayComponent extends ValuedComponent<TooltipDisplay> {
    private static final String HIDE = "hide";
    private static final List<String> COMMONLY_HIDDEN = List.of(HIDE, "attribute_modifiers", "enchantments",
            "stored_enchantments", "dyed_color", "trim", "unbreakable", "potion_contents", "jukebox_playable");

    public TooltipDisplayComponent() {
        super("tooltip_display", DataComponentTypes.TOOLTIP_DISPLAY, "hide, or the ids of the components to hide");
    }

    @Override
    public TooltipDisplay parse(List<String> words) {
        if (words.isEmpty()) {
            throw invalid();
        }
        Set<DataComponentType> hidden = new LinkedHashSet<>();
        boolean hideAll = false;
        for (String word : words) {
            if (HIDE.equalsIgnoreCase(word)) {
                hideAll = true;
            } else {
                hidden.add(componentType(word));
            }
        }
        return TooltipDisplay.tooltipDisplay().hideTooltip(hideAll).hiddenComponents(hidden).build();
    }

    private static DataComponentType componentType(String word) {
        Registry<DataComponentType> types = RegistryAccess.registryAccess().getRegistry(RegistryKey.DATA_COMPONENT_TYPE);
        DataComponentType type = Values.key(word).map(types::get).orElse(null);
        if (type == null) {
            throw new InvalidComponentValue("tooltip_display: there is no component called " + word.toLowerCase(Locale.ROOT));
        }
        return type;
    }

    @Override
    public String describe(TooltipDisplay value) {
        List<String> words = new ArrayList<>();
        if (value.hideTooltip()) {
            words.add(HIDE);
        }
        value.hiddenComponents().stream().map(type -> shortId(type.key()))
                .sorted(Comparator.naturalOrder()).forEach(words::add);
        return String.join(" ", words);
    }

    private static String shortId(Key key) {
        return Key.MINECRAFT_NAMESPACE.equals(key.namespace()) ? key.value() : key.asString();
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return COMMONLY_HIDDEN;
    }
}
