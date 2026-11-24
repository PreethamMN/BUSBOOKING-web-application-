package com.transitflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DriverCreationForm(
        @NotBlank(message = "Full name is required")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        String password,

        @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be a valid 10-digit number")
        String phone,

        @NotBlank(message = "Licence number is required")
        String licenceNumber,

        @NotNull(message = "Licence expiry date is required")
        @Future(message = "Licence expiry date must be in the future")
        LocalDate licenceExpiry
) {}
