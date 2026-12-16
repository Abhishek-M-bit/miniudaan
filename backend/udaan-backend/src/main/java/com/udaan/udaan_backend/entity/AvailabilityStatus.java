package com.udaan.udaan_backend.entity;

/**
 * Availability status displayed on a singer's portfolio and discovery card.
 */
public enum AvailabilityStatus {
    AVAILABLE("Available for Opportunities"),
    OPEN_TO_COLLABORATION("Open to Collaborations"),
    CURRENTLY_BOOKED("Currently Booked");

    private final String label;

    AvailabilityStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
