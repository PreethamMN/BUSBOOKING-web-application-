package com.transitflow.dto;

import com.transitflow.domain.enums.BusCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BusForm(
        @NotBlank(message = "Registration number is required")
        String registrationNumber,

        @NotNull(message = "Category is required")
        BusCategory category,

        @Min(value = 1, message = "Capacity must be at least 1")
        @Max(value = 100, message = "Capacity cannot exceed 100")
        int capacity,

        @Min(value = 1, message = "Seats per row must be at least 1")
        @Max(value = 6, message = "Seats per row cannot exceed 6")
        int seatsPerRow,

        String amenities
) {}
