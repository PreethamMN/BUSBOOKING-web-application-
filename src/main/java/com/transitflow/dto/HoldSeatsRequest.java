package com.transitflow.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record HoldSeatsRequest(
        @NotNull(message = "Trip ID is required")
        Long tripId,

        @NotEmpty(message = "At least one seat must be selected")
        List<String> seatNumbers
) {
}
