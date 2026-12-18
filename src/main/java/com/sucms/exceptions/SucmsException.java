package com.sucms.exceptions;

/**
 * Base checked exception for all application-level errors in SUCMS.
 * Every custom exception extends this class, so the GUI can catch
 * SucmsException once and show a friendly message.
 */
public class SucmsException extends Exception {
    private static final long serialVersionUID = 1L;

    public SucmsException(String message) {
        super(message);
    }
}
