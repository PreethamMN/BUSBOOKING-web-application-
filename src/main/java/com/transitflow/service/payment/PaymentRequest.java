package com.transitflow.service.payment;

import com.transitflow.domain.enums.PaymentMethod;

import java.math.BigDecimal;

public record PaymentRequest(
        String reference,
        BigDecimal amount,
        String simulateOutcome,
        String idempotencyKey,
        PaymentMethod method
) {
}
