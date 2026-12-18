package com.sucms.model;

/** The five categories of users in the system. */
public enum Role {
    STUDENT("Student"),
    FACULTY("Faculty Member"),
    LIBRARIAN("Librarian"),
    EVENT_COORDINATOR("Event Coordinator"),
    ADMINISTRATOR("Administrator");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
