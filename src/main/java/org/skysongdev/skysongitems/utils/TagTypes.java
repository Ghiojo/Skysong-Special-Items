package org.skysongdev.skysongitems.utils;

import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.api.TagType;

import java.util.Locale;
import java.util.Map;

/**
 * Maps the data types tags are stored with to and from the API's {@link TagType}, and the
 * type names config.yml uses. Arrays are stored as Paper's lists of the element type.
 */
public final class TagTypes {
    private static final Map<PersistentDataType<?, ?>, TagType> TYPES = Map.of(
            PersistentDataType.INTEGER, TagType.INT,
            PersistentDataType.FLOAT, TagType.FLOAT,
            PersistentDataType.BOOLEAN, TagType.BOOL,
            PersistentDataType.STRING, TagType.STRING,
            PersistentDataType.LIST.integers(), TagType.INT_ARRAY,
            PersistentDataType.LIST.floats(), TagType.FLOAT_ARRAY,
            PersistentDataType.LIST.booleans(), TagType.BOOL_ARRAY,
            PersistentDataType.LIST.strings(), TagType.STRING_ARRAY);

    private static final Map<String, TagType> CONFIG_NAMES = Map.of(
            "int", TagType.INT, "float", TagType.FLOAT, "bool", TagType.BOOL, "string", TagType.STRING,
            "int_array", TagType.INT_ARRAY, "float_array", TagType.FLOAT_ARRAY,
            "bool_array", TagType.BOOL_ARRAY, "string_array", TagType.STRING_ARRAY);

    private TagTypes() {
        // Static methods only.
    }

    /** The API type for a tag's data type, or null for a data type tags are never configured with. */
    public static TagType of(PersistentDataType<?, ?> type) {
        return type == null ? null : TYPES.get(type);
    }

    /** The data type a tag of this API type is stored as. */
    public static PersistentDataType<?, ?> dataType(TagType type) {
        return switch (type) {
            case INT -> PersistentDataType.INTEGER;
            case FLOAT -> PersistentDataType.FLOAT;
            case BOOL -> PersistentDataType.BOOLEAN;
            case STRING -> PersistentDataType.STRING;
            case INT_ARRAY -> PersistentDataType.LIST.integers();
            case FLOAT_ARRAY -> PersistentDataType.LIST.floats();
            case BOOL_ARRAY -> PersistentDataType.LIST.booleans();
            case STRING_ARRAY -> PersistentDataType.LIST.strings();
        };
    }

    /** The type a config.yml {@code type:} names, such as "int" or "string_array", or null for none. */
    public static TagType parse(String name) {
        return name == null ? null : CONFIG_NAMES.get(name.toLowerCase(Locale.ROOT));
    }

    /** Whether a tag of this data type holds an array. */
    public static boolean isArray(PersistentDataType<?, ?> type) {
        TagType tagType = of(type);
        return tagType != null && tagType.isArray();
    }
}
