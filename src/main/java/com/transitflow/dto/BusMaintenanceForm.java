package com.transitflow.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BusMaintenanceForm(
        @NotNull(message = "Start date is required")
        LocalDate startDate,

        LocalDate endDate,

        @NotBlank(message = "Description is required")
        String description,

        @NotNull(message = "Cost is required")
        @DecimalMin(value = "0.0", message = "Cost cannot be negative")
        BigDecimal cost
) {}
