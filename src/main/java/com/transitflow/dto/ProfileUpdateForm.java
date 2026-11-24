package com.transitflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ProfileUpdateForm(
        @NotBlank(message = "Full name is required")
        String fullName,

        @Pattern(regexp = "^$|^[0-9]{10}$", message = "Phone must be empty or a valid 10-digit number")
        String phone
) {}
