package com.sucms.exceptions;

/**
 * Thrown when an ID that must be unique already exists.
 */
public class DuplicateIdException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public DuplicateIdException(String message) {
        super(message);
    }
}
