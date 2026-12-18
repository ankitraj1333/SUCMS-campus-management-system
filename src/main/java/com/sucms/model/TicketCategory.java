package com.sucms.model;

/**
 * Registration (ticket) categories an event coordinator can offer.
 * Each category applies a multiplier to the event's base fee.
 */
public enum TicketCategory {
    GENERAL("General", 1.0),
    EARLY_BIRD("Early Bird (20% off)", 0.8),
    CAMPUS_MEMBER("Club Member (50% off)", 0.5),
    VOLUNTEER("Volunteer (free)", 0.0);

    private final String displayName;
    private final double feeMultiplier;

    TicketCategory(String displayName, double feeMultiplier) {
        this.displayName = displayName;
        this.feeMultiplier = feeMultiplier;
    }

    public double getFeeMultiplier() {
        return feeMultiplier;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
