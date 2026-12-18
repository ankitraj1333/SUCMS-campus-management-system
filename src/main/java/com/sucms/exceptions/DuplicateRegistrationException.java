package com.sucms.exceptions;

/**
 * Thrown when a participant tries to register twice for the same course/event.
 */
public class DuplicateRegistrationException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
