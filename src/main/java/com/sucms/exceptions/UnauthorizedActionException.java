package com.sucms.exceptions;

/**
 * Thrown when a user tries to perform an operation their role does not allow.
 */
public class UnauthorizedActionException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public UnauthorizedActionException(String message) {
        super(message);
    }
}
