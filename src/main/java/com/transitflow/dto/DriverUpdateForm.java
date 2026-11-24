package com.transitflow.dto;

import com.transitflow.domain.enums.DriverAvailability;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record DriverUpdateForm(
        @NotBlank(message = "Phone number is required")
        String phone,

        @NotBlank(message = "Licence number is required")
        String licenceNumber,

        @NotNull(message = "Licence expiry date is required")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate licenceExpiry,

        @NotNull(message = "Availability status is required")
        DriverAvailability availability
) {
}
