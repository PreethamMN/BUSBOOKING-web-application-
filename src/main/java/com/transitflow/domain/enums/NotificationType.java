package com.transitflow.domain.enums;

/**
 * Categorical type of notifications sent to system users per PRD §6.12.
 */
public enum NotificationType {
    BOOKING_CONFIRMED,
    BOOKING_CANCELLED,
    TRIP_CANCELLED,
    TRIP_DELAYED,
    REFUND_PROCESSED,
    SYSTEM
}
