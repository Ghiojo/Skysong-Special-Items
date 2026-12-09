package org.skysongdev.skysongitems.transform;

import org.skysongdev.skysongitems.components.EditableComponent;

import java.util.List;
import java.util.Locale;

/**
 * What one rule of transformations.yml takes from the new form and what it keeps from
 * the held item.
 *
 * @param parts the parts taken from the new form; empty to swap the whole item
 * @param keep  the ids of the tags and traits this rule keeps on the item, on top of the
 *              ones marked {@code keep_on_transform}; lowercased
 * @param keepComponents the vanilla components the item keeps as the held item has them,
 *                       or keeps without, rather than taking the new form's
 */
public record TransformScope(List<ItemPart> parts, List<String> keep, List<EditableComponent<?>> keepComponents) {
    /** Swaps the whole item and keeps only what is marked {@code keep_on_transform}. */
    public static final TransformScope WHOLE_ITEM = new TransformScope(List.of(), List.of());

    public TransformScope {
        parts = List.copyOf(parts);
        keep = keep.stream().map(id -> id.toLowerCase(Locale.ROOT)).toList();
        keepComponents = List.copyOf(keepComponents);
    }

    /** Takes these parts and keeps these tags and traits, and no components. */
    public TransformScope(List<ItemPart> parts, List<String> keep) {
        this(parts, keep, List.of());
    }
}
