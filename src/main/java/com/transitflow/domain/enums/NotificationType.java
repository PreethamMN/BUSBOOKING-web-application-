package com.transitflow.domain.enums;

/**
 * Categorical type of notifications sent to system users per PRD §6.12.
 */
public enum NotificationType {
    BOOKING_CONFIRMED,
    PAYMENT_FAILED,
    BOOKING_CANCELLED,
    REFUND_PROCESSED,
    TRIP_CANCELLED,
    TRIP_DELAYED,
    TRIP_STATUS_CHANGED,
    DRIVER_ASSIGNED,
    DEPARTURE_REMINDER,
    ADMIN_ANNOUNCEMENT,
    PASSWORD_RESET,
    SYSTEM
}
