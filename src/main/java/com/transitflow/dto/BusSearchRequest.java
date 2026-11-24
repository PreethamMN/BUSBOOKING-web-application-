package com.transitflow.dto;

import com.transitflow.domain.enums.BusCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record BusSearchRequest(
        @NotBlank(message = "Origin city is required")
        String source,

        @NotBlank(message = "Destination city is required")
        String destination,

        @NotNull(message = "Journey date is required")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate date,

        BusCategory category,
        DepartureWindow window,
        SearchSort sort
) {
    public BusSearchRequest {
        if (sort == null) {
            sort = SearchSort.DEPARTURE;
        }
    }
}
