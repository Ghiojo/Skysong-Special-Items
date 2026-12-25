package org.skysongdev.skysongitems.utils;

import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.api.ExtraLorePosition;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * A trait that prints one line of lore, {@code type: printable} in config.yml, with
 * {@code $1}, {@code $2}... standing for the item's values of its value tags. The line goes
 * {@link ExtraLorePosition#afterLore() after the lore} unless its {@link #getPlacement()
 * placement} says otherwise, and printable traits next to each other share one paragraph.
 */
public class PrintableTrait extends Trait {
    protected String printable;
    private TraitListTrait.Placement placement;

    public PrintableTrait(String id, String type, String item, String name, String description, String printable, ArrayList<String> valuetags, int weight) {
        super(id, type, item, name, description);
        this.printable = printable;
        setValueTags(valuetags);
        this.placement = new TraitListTrait.Placement(ExtraLorePosition.afterLore(), LoreSpacing.PARAGRAPH, null, weight);
    }

    public String getParsedPrinting(ItemStack item){
        String parsed = printable;
        String regex = "\\$[1-9]";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(parsed);
        StringBuffer result = new StringBuffer();

        List<String> valuetags = getValueTags();
        while(matcher.find()){
            int index = Integer.parseInt(matcher.group().substring(1)) - 1;
            if (index >= 0 && index < valuetags.size()) {
                PersistentDataType<?,?> type = getPlugin().getTagRegistry().getType(ItemKeys.named(valuetags.get(index)));
                if(item.getItemMeta().getPersistentDataContainer().has(ItemKeys.named(valuetags.get(index)), type)) {
                    String value = item.getItemMeta().getPersistentDataContainer().get(ItemKeys.named(valuetags.get(index)), type).toString();
                    matcher.appendReplacement(result, value);
                }
            }
        }
        matcher.appendTail(result);
        return result.toString();
    }

    public int getWeight(){
        return placement.weight();
    }

    /** Where the line goes, how it meets what is next to it, and its weight among the lines there. */
    public TraitListTrait.Placement getPlacement() {
        return placement;
    }

    public void setPlacement(TraitListTrait.Placement placement) {
        this.placement = Objects.requireNonNull(placement, "placement");
    }

    @Override
    public String getType(){
        return "printable";
    }
}
