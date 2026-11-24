package com.transitflow.event;

import java.time.LocalDateTime;

/**
 * Domain event published when a driver is assigned to an upcoming trip.
 */
public record DriverAssignedEvent(
        Long driverUserId,
        Long tripId,
        String routeCode,
        LocalDateTime departureAt
) {
}
