package com.transitflow.dto;

import com.transitflow.domain.enums.ComplaintCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Passenger complaint submission form.
 */
public record ComplaintForm(
        String bookingReference,

        @NotNull(message = "Complaint category is required")
        ComplaintCategory category,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title cannot exceed 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(max = 4000, message = "Description cannot exceed 4000 characters")
        String description
) {
}
