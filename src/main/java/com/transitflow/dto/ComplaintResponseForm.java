package com.transitflow.dto;

import com.transitflow.domain.enums.ComplaintStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Administrative complaint response and status update form.
 */
public record ComplaintResponseForm(
        @NotBlank(message = "Response message is required")
        @Size(max = 4000, message = "Response cannot exceed 4000 characters")
        String message,

        ComplaintStatus status
) {
}
