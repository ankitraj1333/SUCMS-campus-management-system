package com.sucms.exceptions;

/**
 * Thrown when an event has reached its maximum capacity.
 */
public class EventFullException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public EventFullException(String message) {
        super(message);
    }
}
