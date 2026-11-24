package com.transitflow.service.transport;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Trip;
import com.transitflow.exception.*;
import com.transitflow.repository.TripRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Default implementation validating operational status, driver credentials, and schedule conflicts.
 */
@Component
public class DefaultAssignmentValidator implements AssignmentValidator {

    private final TripRepository tripRepository;
    private final AppProperties appProperties;

    public DefaultAssignmentValidator(TripRepository tripRepository, AppProperties appProperties) {
        this.tripRepository = tripRepository;
        this.appProperties = appProperties;
    }

    @Override
    public void validate(Bus bus, Driver driver, LocalDate tripDate,
                         LocalDateTime departureAt, LocalDateTime arrivalAt,
                         Long excludeTripId) {
        int bufferMinutes = appProperties.trips().turnaroundBufferMinutes();

        // 1. Bus operational check
        if (!bus.isOperational()) {
            throw new BusNotOperationalException("Bus " + bus.getRegistrationNumber() +
                    " is not operational (status: " + bus.getStatus() + ")");
        }

        // 2. Driver availability check
        if (driver.getAvailability() != DriverAvailability.AVAILABLE) {
            throw new DriverUnavailableException("Driver " + driver.getFullName() +
                    " is currently " + driver.getAvailability());
        }

        // 3. Driver licence validity check
        if (!driver.isLicenceValid(tripDate)) {
            throw new DriverLicenseExpiredException("Driver licence expired on " +
                    driver.getLicenceExpiry() + " for journey date " + tripDate);
        }

        // 4. Bus overlap check
        LocalDate windowStart = tripDate.minusDays(1);
        LocalDate windowEnd = tripDate.plusDays(1);
        List<Trip> busTrips = tripRepository.findCandidateOverlapsForBus(bus.getId(), windowStart, windowEnd, TripStatus.CANCELLED);
        validateBusNoOverlap(bus, departureAt, arrivalAt, busTrips, excludeTripId, bufferMinutes);

        // 5. Driver overlap check
        List<Trip> driverTrips = tripRepository.findCandidateOverlapsForDriver(driver.getId(), windowStart, windowEnd, TripStatus.CANCELLED);
        validateDriverNoOverlap(driver, departureAt, arrivalAt, driverTrips, excludeTripId, bufferMinutes);
    }

    @Override
    public void validateBusNoOverlap(Bus bus, LocalDateTime departureAt, LocalDateTime arrivalAt,
                                     List<Trip> existingTrips, Long excludeTripId, int bufferMinutes) {
        if (!bus.isOperational()) {
            throw new BusNotOperationalException("Bus " + bus.getRegistrationNumber() +
                    " is not operational (status: " + bus.getStatus() + ")");
        }

        LocalDateTime candStart = departureAt;
        LocalDateTime candEnd = arrivalAt.plusMinutes(bufferMinutes);

        for (Trip existing : existingTrips) {
            if (existing.isCancelled()) {
                continue;
            }
            if (excludeTripId != null && excludeTripId.equals(existing.getId())) {
                continue;
            }

            LocalDateTime existStart = existing.getDepartureAt();
            LocalDateTime existEnd = existing.getArrivalAt().plusMinutes(bufferMinutes);

            if (candStart.isBefore(existEnd) && existStart.isBefore(candEnd)) {
                throw new BusScheduleConflictException("Bus " + bus.getRegistrationNumber() +
                        " conflicts with trip " + (existing.getRoute() != null ? existing.getRoute().getCode() : existing.getId()) +
                        " departing at " + existStart + " and arriving at " + existing.getArrivalAt() +
                        " (buffer: " + bufferMinutes + "m)");
            }
        }
    }

    @Override
    public void validateDriverNoOverlap(Driver driver, LocalDateTime departureAt, LocalDateTime arrivalAt,
                                        List<Trip> existingTrips, Long excludeTripId, int bufferMinutes) {
        if (driver.getAvailability() != DriverAvailability.AVAILABLE) {
            throw new DriverUnavailableException("Driver " + driver.getFullName() +
                    " is currently " + driver.getAvailability());
        }

        LocalDate tripDate = departureAt.toLocalDate();
        if (!driver.isLicenceValid(tripDate)) {
            throw new DriverLicenseExpiredException("Driver licence expired on " +
                    driver.getLicenceExpiry() + " for journey date " + tripDate);
        }

        LocalDateTime candStart = departureAt;
        LocalDateTime candEnd = arrivalAt.plusMinutes(bufferMinutes);

        for (Trip existing : existingTrips) {
            if (existing.isCancelled()) {
                continue;
            }
            if (excludeTripId != null && excludeTripId.equals(existing.getId())) {
                continue;
            }

            LocalDateTime existStart = existing.getDepartureAt();
            LocalDateTime existEnd = existing.getArrivalAt().plusMinutes(bufferMinutes);

            if (candStart.isBefore(existEnd) && existStart.isBefore(candEnd)) {
                throw new DriverScheduleConflictException("Driver " + driver.getFullName() +
                        " conflicts with trip " + (existing.getRoute() != null ? existing.getRoute().getCode() : existing.getId()) +
                        " departing at " + existStart + " and arriving at " + existing.getArrivalAt() +
                        " (buffer: " + bufferMinutes + "m)");
            }
        }
    }
}
