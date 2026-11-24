package com.transitflow.dto.tracking;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Visual timeline stop element capturing scheduled vs estimated timing and status per PRD §6.11.
 */
public record StopProgress(
        int stopOrder,
        String stopName,
        BigDecimal distanceFromSourceKm,
        int minutesFromDeparture,
        LocalDateTime scheduledArrival,
        LocalDateTime estimatedArrival,
        StopProgressState state,
        Double latitude,
        Double longitude,
        long delayMinutes
) {
}
