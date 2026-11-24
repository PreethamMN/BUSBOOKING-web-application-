package com.transitflow.dto.report;

/**
 * Driver assignment and trip completion tracking row record.
 */
public record DriverAssignmentRow(
        String driverName,
        String licenceNumber,
        Long totalTripsAssigned,
        Long completedTrips
) {
}
