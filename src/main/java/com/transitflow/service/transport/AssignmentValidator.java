package com.transitflow.service.transport;

import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Trip;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Contract for validating operational status and schedule conflicts for bus and driver assignments.
 */
public interface AssignmentValidator {

    void validate(Bus bus, Driver driver, LocalDate tripDate,
                  LocalDateTime departureAt, LocalDateTime arrivalAt,
                  Long excludeTripId);

    void validateBusNoOverlap(Bus bus, LocalDateTime departureAt, LocalDateTime arrivalAt,
                             List<Trip> existingTrips, Long excludeTripId, int bufferMinutes);

    void validateDriverNoOverlap(Driver driver, LocalDateTime departureAt, LocalDateTime arrivalAt,
                                List<Trip> existingTrips, Long excludeTripId, int bufferMinutes);
}
