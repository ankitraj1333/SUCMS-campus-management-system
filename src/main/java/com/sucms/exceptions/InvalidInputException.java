package com.sucms.exceptions;

/**
 * Thrown for invalid marks, credits, fee, capacity, date/time or other bad input.
 */
public class InvalidInputException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
