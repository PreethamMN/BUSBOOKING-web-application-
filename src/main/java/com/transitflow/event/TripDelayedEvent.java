package com.transitflow.event;

import java.time.LocalDateTime;

/**
 * Domain event dispatched when a trip experiences operational delays exceeding threshold per PRD §6.12.
 */
public record TripDelayedEvent(
        Long tripId,
        String routeCode,
        String routeName,
        int delayMinutes,
        LocalDateTime newEstimatedArrival,
        LocalDateTime timestamp
) {
}
