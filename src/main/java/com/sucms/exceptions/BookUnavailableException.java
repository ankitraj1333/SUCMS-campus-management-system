package com.sucms.exceptions;

/**
 * Thrown when a book has no available copies to issue.
 */
public class BookUnavailableException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public BookUnavailableException(String message) {
        super(message);
    }
}
