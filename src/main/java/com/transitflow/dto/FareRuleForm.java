package com.transitflow.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record FareRuleForm(
        @NotNull(message = "Base rate per km is required")
        @DecimalMin(value = "0.01", message = "Base rate must be positive")
        BigDecimal baseRatePerKm,

        @NotNull(message = "Category multiplier is required")
        @DecimalMin(value = "0.50", message = "Multiplier must be at least 0.5")
        BigDecimal categoryMultiplier,

        @NotNull(message = "Reservation fee is required")
        @DecimalMin(value = "0.00", message = "Reservation fee cannot be negative")
        BigDecimal reservationFee,

        @NotNull(message = "Minimum fare is required")
        @DecimalMin(value = "0.00", message = "Minimum fare cannot be negative")
        BigDecimal minimumFare,

        @NotNull(message = "Flat fare distance threshold is required")
        BigDecimal flatFareDistanceThresholdKm,

        @NotNull(message = "Flat fare rate is required")
        BigDecimal flatFareRate,

        boolean active
) {
}
