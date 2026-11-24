package com.transitflow.dto;

import java.time.LocalTime;

public enum DepartureWindow {
    MORNING("Morning (05:00 - 12:00)") {
        @Override
        public boolean matches(LocalTime time) {
            return !time.isBefore(LocalTime.of(5, 0)) && time.isBefore(LocalTime.of(12, 0));
        }
    },
    AFTERNOON("Afternoon (12:00 - 17:00)") {
        @Override
        public boolean matches(LocalTime time) {
            return !time.isBefore(LocalTime.of(12, 0)) && time.isBefore(LocalTime.of(17, 0));
        }
    },
    EVENING("Evening (17:00 - 21:00)") {
        @Override
        public boolean matches(LocalTime time) {
            return !time.isBefore(LocalTime.of(17, 0)) && time.isBefore(LocalTime.of(21, 0));
        }
    },
    NIGHT("Night (21:00 - 05:00)") {
        @Override
        public boolean matches(LocalTime time) {
            return !time.isBefore(LocalTime.of(21, 0)) || time.isBefore(LocalTime.of(5, 0));
        }
    };

    private final String displayName;

    DepartureWindow(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public abstract boolean matches(LocalTime time);
}
