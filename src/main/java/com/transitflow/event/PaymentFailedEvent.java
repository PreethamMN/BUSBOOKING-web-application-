package com.transitflow.event;

/**
 * Domain event published when a payment transaction fails.
 */
public record PaymentFailedEvent(
        Long passengerUserId,
        String reference,
        String reason
) {
}
