package com.sucms.model;

/** Supported event categories. */
public enum EventCategory {
    WORKSHOP("Workshop"),
    SEMINAR("Seminar"),
    CULTURAL("Cultural Event"),
    TECHNICAL("Technical Event"),
    COMPETITION("Competition");

    private final String displayName;

    EventCategory(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
