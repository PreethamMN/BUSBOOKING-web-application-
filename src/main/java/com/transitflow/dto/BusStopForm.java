package com.transitflow.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record BusStopForm(
        @NotBlank(message = "Stop name is required")
        String stopName,

        @Min(value = 1, message = "Stop order must be >= 1")
        int stopOrder,

        @NotNull(message = "Distance from source is required")
        @DecimalMin(value = "0.0", message = "Distance cannot be negative")
        BigDecimal distanceFromSourceKm,

        @Min(value = 0, message = "Minutes from departure must be non-negative")
        int minutesFromDeparture,

        Double latitude,
        Double longitude
) {}
