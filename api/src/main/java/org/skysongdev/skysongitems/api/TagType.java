package org.skysongdev.skysongitems.api;

/**
 * The type of value a SkysongItems tag holds, as configured with {@code type:} in config.yml.
 *
 * <p>Since 1.31.0 a tag can also hold an array: an ordered list of values of one type, read
 * back as an immutable {@code List}. Code that switches over this enum should have a
 * {@code default} branch, since later versions may add types.
 */
public enum TagType {
    /** A whole number, {@code type: int}. */
    INT,
    /** A decimal number, {@code type: float}. */
    FLOAT,
    /** True or false, {@code type: bool}. */
    BOOL,
    /** Text, {@code type: string}. */
    STRING,
    /** Whole numbers, {@code type: int_array}. @since 1.31.0 */
    INT_ARRAY,
    /** Decimal numbers, {@code type: float_array}. @since 1.31.0 */
    FLOAT_ARRAY,
    /** Trues and falses, {@code type: bool_array}. @since 1.31.0 */
    BOOL_ARRAY,
    /** Texts, {@code type: string_array}. @since 1.31.0 */
    STRING_ARRAY;

    /**
     * Whether a tag of this type holds an array of values.
     *
     * @since 1.31.0
     */
    public boolean isArray() {
        return this == INT_ARRAY || this == FLOAT_ARRAY || this == BOOL_ARRAY || this == STRING_ARRAY;
    }

    /**
     * The type of each value of an array, such as {@link #INT} for {@link #INT_ARRAY}; a type
     * that isn't an array gives itself.
     *
     * @since 1.31.0
     */
    public TagType elementType() {
        return switch (this) {
            case INT_ARRAY -> INT;
            case FLOAT_ARRAY -> FLOAT;
            case BOOL_ARRAY -> BOOL;
            case STRING_ARRAY -> STRING;
            default -> this;
        };
    }
}
