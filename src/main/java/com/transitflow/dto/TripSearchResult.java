package com.transitflow.dto;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.util.Money;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TripSearchResult(
        Long tripId,
        String routeCode,
        String source,
        String destination,
        BusCategory category,
        String busRegistration,
        int capacity,
        long availableSeats,
        LocalDateTime departureAt,
        LocalDateTime arrivalAt,
        int durationMinutes,
        BigDecimal farePerSeat
) {
    public TripSearchResult {
        farePerSeat = Money.of(farePerSeat);
    }
}
