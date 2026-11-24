package com.transitflow.dto.tracking;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Composite view DTO encapsulating real-time bus location, trajectory, and progress per PRD §6.11.
 */
public record TripTrackingDto(
        Long tripId,
        String routeCode,
        String routeName,
        String source,
        String destination,
        String busRegistration,
        String busCategory,
        String driverName,
        String status,
        LocalDateTime scheduledDeparture,
        LocalDateTime scheduledArrival,
        LocalDateTime estimatedArrival,
        int delayMinutes,
        Double currentLatitude,
        Double currentLongitude,
        Double currentSpeedKmh,
        Integer lastStopOrder,
        LocalDateTime lastRecordedAt,
        List<StopProgress> stops
) {
}
