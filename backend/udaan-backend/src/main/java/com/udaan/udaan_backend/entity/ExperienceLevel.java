package com.udaan.udaan_backend.entity;

/**
 * Singer experience tiers for portfolio and discovery filtering.
 */
public enum ExperienceLevel {
    BEGINNER("Beginner"),
    EMERGING("Emerging"),
    PROFESSIONAL("Professional");

    private final String label;

    ExperienceLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
