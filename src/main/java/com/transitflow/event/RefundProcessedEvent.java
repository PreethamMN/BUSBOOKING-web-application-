package com.transitflow.event;

import java.math.BigDecimal;

/**
 * Domain event published when a passenger refund is successfully processed.
 */
public record RefundProcessedEvent(
        Long passengerUserId,
        String reference,
        BigDecimal refundAmount
) {
}
