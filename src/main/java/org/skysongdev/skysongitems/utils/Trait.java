package org.skysongdev.skysongitems.utils;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;

public class Trait {
    private String id;
    private String type;
    private ItemStack item;
    private String name;
    private String description;
    private boolean keptOnTransform;
    private boolean hidden;
    private List<String> valueTags = List.of();
    private String listEntry = "";
    private ArrayLore.Mode listArrays;
    private String listSubentry;

    public Trait(String id, String type, String item, String name, String description) {
        this.id = id;
        this.type = type;
        Material mat = Material.getMaterial(item);
        if (mat != null) {
            this.item = new ItemStack(mat);
        } else {
            this.item = new ItemStack(Material.BARRIER);
        }
        this.name = name;
        this.description = description;
    }
    public String getId() {
        return id;
    }
    public String getPropType() {
        return type;
    }
    public ItemStack getItem() {
        return item;
    }
    public String getName() {
        return name;
    }
    public String getDescription() {
        return description;
    }

    public String getType(){
        return "base";
    }

    /** Whether the trait stays on an item when the item transforms into another form. */
    public boolean isKeptOnTransform() {
        return keptOnTransform;
    }

    public void setKeptOnTransform(boolean keptOnTransform) {
        this.keptOnTransform = keptOnTransform;
    }

    /**
     * Whether {@code /si trait view} and {@code /si details} leave the trait out. The item
     * still has it, it still prints its lore and trait lists still list it.
     */
    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    /**
     * The tags whose values belong to this trait, in order: {@code valuetags} in config.yml.
     * A printable trait prints them as {@code $1}, {@code $2}...; any other trait only
     * references them. Adding the trait to an item gives it empty values for these tags,
     * and a trait kept on transform keeps them too.
     */
    public List<String> getValueTags() {
        return valueTags;
    }

    public void setValueTags(List<String> valueTags) {
        this.valueTags = List.copyOf(valueTags);
    }

    /**
     * How a trait list prints this trait, {@code listentry} in config.yml, in place of the
     * list's own entry; empty when the trait uses the list's entry.
     */
    public String getListEntry() {
        return listEntry;
    }

    public void setListEntry(String listEntry) {
        this.listEntry = listEntry == null ? "" : listEntry;
    }

    /**
     * How trait lists show this trait's array values, {@code listarrays} in config.yml, in
     * place of the list's own {@code arrays}; empty when the trait uses the list's.
     */
    public Optional<ArrayLore.Mode> getListArrays() {
        return Optional.ofNullable(listArrays);
    }

    public void setListArrays(ArrayLore.Mode listArrays) {
        this.listArrays = listArrays;
    }

    /** The sub-line trait lists use for this trait, {@code listsubentry}, or null for the list's own. */
    public String getListSubentry() {
        return listSubentry;
    }

    public void setListSubentry(String listSubentry) {
        this.listSubentry = listSubentry;
    }
}
