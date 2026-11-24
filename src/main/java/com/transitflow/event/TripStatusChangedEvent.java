package com.transitflow.event;

import com.transitflow.domain.enums.TripStatus;

/**
 * Domain event published when a trip changes operational status.
 */
public record TripStatusChangedEvent(
        Long tripId,
        TripStatus oldStatus,
        TripStatus newStatus,
        String routeCode
) {
}
