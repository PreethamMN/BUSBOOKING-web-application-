package com.transitflow.domain.enums;

/**
 * Categorization of bus types and comfort levels.
 * Includes display name for UI rendering and fare calculation multipliers.
 */
public enum BusCategory {
    ORDINARY("Ordinary"),
    EXPRESS("Express"),
    AC("AC"),
    NON_AC("Non-AC"),
    ELECTRIC("Electric"),
    SLEEPER("Sleeper");

    private final String displayName;

    BusCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
