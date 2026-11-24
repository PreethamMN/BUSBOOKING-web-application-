package com.transitflow.dto;

public enum SearchSort {
    DEPARTURE("Departure Time"),
    FARE("Price (Lowest first)"),
    DURATION("Fastest Journey");

    private final String displayName;

    SearchSort(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
