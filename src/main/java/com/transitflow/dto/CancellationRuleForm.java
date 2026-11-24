package com.transitflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CancellationRuleForm(
        @NotNull(message = "Refund percentage is required")
        @DecimalMin(value = "0.00", message = "Percentage cannot be negative")
        @DecimalMax(value = "100.00", message = "Percentage cannot exceed 100%")
        BigDecimal refundPercentage,

        @NotBlank(message = "Description is required")
        String description,

        boolean active
) {
}
