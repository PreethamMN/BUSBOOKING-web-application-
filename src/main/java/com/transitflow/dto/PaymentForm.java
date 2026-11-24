package com.transitflow.dto;

import com.transitflow.domain.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PaymentForm(
        @NotNull(message = "Payment method is required")
        PaymentMethod method,

        String simulateOutcome,

        @NotBlank(message = "Idempotency key is required")
        String idempotencyKey
) {
}
