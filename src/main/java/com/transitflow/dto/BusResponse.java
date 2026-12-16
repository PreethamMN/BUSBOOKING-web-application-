package com.transitflow.dto;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.BusStatus;
import com.transitflow.domain.model.Bus;

/**
 * Clean API projection DTO for bus fleet endpoints.
 */
public record BusResponse(
        Long id,
        String registrationNumber,
        BusCategory category,
        int capacity,
        int seatsPerRow,
        String amenities,
        BusStatus status
) {
    public static BusResponse fromEntity(Bus bus) {
        return new BusResponse(
                bus.getId(),
                bus.getRegistrationNumber(),
                bus.getCategory(),
                bus.getCapacity(),
                bus.getSeatsPerRow(),
                bus.getAmenities(),
                bus.getStatus()
        );
    }
}
