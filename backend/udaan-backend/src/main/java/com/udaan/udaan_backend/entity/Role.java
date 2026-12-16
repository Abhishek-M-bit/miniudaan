package com.udaan.udaan_backend.entity;

import java.util.Locale;

/**
 * Supported user roles and backward-compatible legacy role normalization.
 */
public enum Role {
    SINGER,
    ORGANIZER,
    ADMIN;

    public static final String DEFAULT_LEGACY_ROLE = SINGER.name();

    /**
     * Maps persisted role values safely so legacy accounts ("USER" or null/blank)
     * continue operating as SINGER accounts without ever elevating to ORGANIZER or ADMIN.
     */
    public static String resolveEffectiveRole(String storedRole) {
        if (storedRole == null || storedRole.isBlank()) {
            return DEFAULT_LEGACY_ROLE;
        }
        String normalized = storedRole.trim().toUpperCase(Locale.ROOT);
        if ("USER".equals(normalized)) {
            return SINGER.name();
        }
        if (SINGER.name().equals(normalized)
                || ORGANIZER.name().equals(normalized)
                || ADMIN.name().equals(normalized)) {
            return normalized;
        }
        return DEFAULT_LEGACY_ROLE;
    }

    /**
     * Validates roles permitted during public self-registration.
     */
    public static String validatePublicRegistrationRole(String requestedRole) {
        if (requestedRole == null || requestedRole.isBlank()) {
            throw new IllegalArgumentException("Please select a role: SINGER or ORGANIZER");
        }
        String normalized = requestedRole.trim().toUpperCase(Locale.ROOT);
        if (SINGER.name().equals(normalized) || ORGANIZER.name().equals(normalized)) {
            return normalized;
        }
        if (ADMIN.name().equals(normalized)) {
            throw new IllegalArgumentException("ADMIN role cannot be assigned during public registration");
        }
        throw new IllegalArgumentException("Invalid role. Allowed registration roles: SINGER, ORGANIZER");
    }
}
