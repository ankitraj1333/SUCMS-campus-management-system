package com.sucms.exceptions;

/**
 * Thrown when a course has reached its maximum capacity.
 */
public class CourseFullException extends SucmsException {
    private static final long serialVersionUID = 1L;

    public CourseFullException(String message) {
        super(message);
    }
}
