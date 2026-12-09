package org.skysongdev.skysongitems.components;

/**
 * A value typed for a component that the component doesn't take. The message says what it
 * takes, for example "max_stack_size takes a whole number from 1 to 99", and is shown to
 * staff as it is.
 */
public class InvalidComponentValue extends IllegalArgumentException {
    public InvalidComponentValue(String message) {
        super(message);
    }
}
