package com.transitflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public record RouteForm(
        @NotBlank(message = "Route code is required")
        String code,

        @NotBlank(message = "Source location is required")
        String source,

        @NotBlank(message = "Destination location is required")
        String destination,

        @NotNull(message = "Total distance is required")
        @DecimalMin(value = "0.1", message = "Distance must be greater than zero")
        BigDecimal distanceKm,

        @Min(value = 1, message = "Duration must be at least 1 minute")
        int estDurationMinutes,

        @Valid
        List<BusStopForm> stops
) {
    public RouteForm {
        if (stops == null) {
            stops = new ArrayList<>();
        }
    }
}
