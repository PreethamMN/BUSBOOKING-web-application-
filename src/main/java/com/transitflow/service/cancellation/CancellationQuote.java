package com.transitflow.service.cancellation;

import java.math.BigDecimal;

/**
 * Result of a cancellation policy evaluation per PRD §6.10.
 */
public record CancellationQuote(
        boolean allowed,
        BigDecimal refundAmount,
        BigDecimal chargeAmount,
        String reason
) {
}
