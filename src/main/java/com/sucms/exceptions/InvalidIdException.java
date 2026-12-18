package com.sucms.exceptions;

/**
 * Thrown when a user, book, course, event or record ID does not exist.
 */
public class InvalidIdException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public InvalidIdException(String message) {
        super(message);
    }
}
