package com.transitflow.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record ScheduleForm(
        @NotNull(message = "Route is required")
        Long routeId,

        @NotNull(message = "Default bus is required")
        Long defaultBusId,

        @NotNull(message = "Default driver is required")
        Long defaultDriverId,

        @NotNull(message = "Departure time is required")
        @DateTimeFormat(pattern = "HH:mm")
        LocalTime departureTime,

        @NotEmpty(message = "At least one operating day must be selected")
        Set<DayOfWeek> daysOfWeek,

        @NotNull(message = "Validity start date is required")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate validFrom,

        @NotNull(message = "Validity end date is required")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate validTo
) {
}
