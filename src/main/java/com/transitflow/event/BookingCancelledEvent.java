package com.transitflow.event;

import java.math.BigDecimal;

/**
 * Domain application event fired when a confirmed booking is cancelled per PRD §6.12.
 */
public record BookingCancelledEvent(
        Long bookingId,
        String reference,
        Long passengerId,
        BigDecimal refundAmount,
        String reason
) {
}
