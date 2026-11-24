package com.transitflow.dto.report;

import com.transitflow.domain.enums.BusCategory;

/**
 * Fleet vehicle operational utilization row record.
 */
public record BusUtilizationRow(
        String registrationNumber,
        BusCategory category,
        Long totalTrips,
        Double scheduledHours,
        Double utilizationPercentage
) {
}
