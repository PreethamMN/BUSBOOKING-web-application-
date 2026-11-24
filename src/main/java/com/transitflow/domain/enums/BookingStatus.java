package com.transitflow.domain.enums;

/**
 * Lifecycle status of a ticket reservation per PRD §10 and §11.
 */
public enum BookingStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    CANCELLED,
    EXPIRED
}
