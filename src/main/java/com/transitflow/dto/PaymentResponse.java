package com.transitflow.dto;

import java.math.BigDecimal;

public record PaymentResponse(
        String status,
        String gatewayReference,
        BigDecimal amount,
        String ticketNumber,
        String message
) {
}
