package com.transitflow.dto.tracking;

/**
 * Status of an individual transit stop along a trip trajectory per PRD §6.11.
 */
public enum StopProgressState {
    PASSED,
    CURRENT,
    UPCOMING
}
