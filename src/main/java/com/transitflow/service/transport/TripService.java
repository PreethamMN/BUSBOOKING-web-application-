package com.transitflow.service.transport;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.SeatStatus;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.TripSeat;
import com.transitflow.event.DriverAssignedEvent;
import com.transitflow.event.TripStatusChangedEvent;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.BusRepository;
import com.transitflow.repository.DriverRepository;
import com.transitflow.repository.TripRepository;
import com.transitflow.repository.TripSeatRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service managing trip operations, driver status advancement, bus/driver reassignments, and cancellations.
 */
@Service
@Transactional
public class TripService {

    private static final Logger log = LoggerFactory.getLogger(TripService.class);

    private final TripRepository tripRepository;
    private final TripSeatRepository tripSeatRepository;
    private final BusRepository busRepository;
    private final DriverRepository driverRepository;
    private final AssignmentValidator assignmentValidator;
    private final SeatLayoutGenerator seatLayoutGenerator;
    private final AppProperties appProperties;
    private final Clock clock;
    private final AuditService auditService;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;
    private final com.transitflow.service.cancellation.CancellationService cancellationService;

    public TripService(TripRepository tripRepository,
                       TripSeatRepository tripSeatRepository,
                       BusRepository busRepository,
                       DriverRepository driverRepository,
                       AssignmentValidator assignmentValidator,
                       SeatLayoutGenerator seatLayoutGenerator,
                       AppProperties appProperties,
                       Clock clock,
                       AuditService auditService,
                       org.springframework.context.ApplicationEventPublisher eventPublisher,
                       @org.springframework.context.annotation.Lazy com.transitflow.service.cancellation.CancellationService cancellationService) {
        this.tripRepository = tripRepository;
        this.tripSeatRepository = tripSeatRepository;
        this.busRepository = busRepository;
        this.driverRepository = driverRepository;
        this.assignmentValidator = assignmentValidator;
        this.seatLayoutGenerator = seatLayoutGenerator;
        this.appProperties = appProperties;
        this.clock = clock;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
        this.cancellationService = cancellationService;
    }

    @Transactional(readOnly = true)
    public List<Trip> searchTrips(LocalDate date, Long routeId, TripStatus status) {
        return tripRepository.searchTrips(date, routeId, status);
    }

    @Transactional(readOnly = true)
    public Trip getRequiredTrip(Long id) {
        return tripRepository.findByIdWithDetails(id)
                .or(() -> tripRepository.findById(id))
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<TripSeat> getTripSeats(Long tripId) {
        return tripSeatRepository.findByTripIdOrderBySeatNumberAsc(tripId);
    }

    @Transactional(readOnly = true)
    public List<Trip> listTodayDriverTrips(Long driverUserId) {
        LocalDate today = LocalDate.now(clock);
        return tripRepository.findTodayByDriverId(driverUserId, today);
    }

    @Transactional(readOnly = true)
    public List<Trip> listUpcomingDriverTrips(Long driverUserId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return tripRepository.findUpcomingByDriverId(driverUserId, now);
    }

    public Trip reassignBus(Long tripId, Long newBusId, Long actorUserId) {
        Trip trip = getRequiredTrip(tripId);
        Bus newBus = busRepository.findById(newBusId)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with ID: " + newBusId));

        if (trip.getBus().getId().equals(newBusId)) {
            return trip;
        }

        // Rule 20: New bus capacity >= booked or held seats
        long activeBookedOrHeld = tripSeatRepository.countByTripIdAndStatus(tripId, SeatStatus.BOOKED)
                + tripSeatRepository.countByTripIdAndStatus(tripId, SeatStatus.HELD);
        if (newBus.getCapacity() < activeBookedOrHeld) {
            throw new ValidationException("Cannot reassign to bus with capacity " + newBus.getCapacity() +
                    " because trip already has " + activeBookedOrHeld + " booked/held seats");
        }

        int bufferMinutes = appProperties.trips().turnaroundBufferMinutes();
        LocalDate windowStart = trip.getTripDate().minusDays(1);
        LocalDate windowEnd = trip.getTripDate().plusDays(1);
        List<Trip> existingTrips = tripRepository.findCandidateOverlapsForBus(newBusId, windowStart, windowEnd, TripStatus.CANCELLED);
        assignmentValidator.validateBusNoOverlap(newBus, trip.getDepartureAt(), trip.getArrivalAt(), existingTrips, trip.getId(), bufferMinutes);

        Bus oldBus = trip.getBus();
        trip.reassignBus(newBus);

        // If no bookings or holds exist yet, regenerate the seats to match the new bus layout
        if (activeBookedOrHeld == 0) {
            tripSeatRepository.deleteAll(tripSeatRepository.findByTripIdOrderBySeatNumberAsc(tripId));
            List<String> newSeats = seatLayoutGenerator.generateSeatNumbers(newBus.getCapacity(), newBus.getSeatsPerRow());
            List<TripSeat> seats = newSeats.stream().map(s -> new TripSeat(trip, s)).toList();
            tripSeatRepository.saveAll(seats);
        }

        Trip saved = tripRepository.save(trip);
        auditService.record(actorUserId, "REASSIGN_BUS", "Trip", saved.getId(),
                "Reassigned bus from " + oldBus.getRegistrationNumber() + " to " + newBus.getRegistrationNumber());
        log.info("Trip {} bus reassigned to {}", tripId, newBus.getRegistrationNumber());
        return saved;
    }

    public Trip reassignDriver(Long tripId, Long newDriverId, Long actorUserId) {
        Trip trip = getRequiredTrip(tripId);
        Driver newDriver = driverRepository.findById(newDriverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with ID: " + newDriverId));

        if (trip.getDriver().getId().equals(newDriverId)) {
            return trip;
        }

        int bufferMinutes = appProperties.trips().turnaroundBufferMinutes();
        LocalDate windowStart = trip.getTripDate().minusDays(1);
        LocalDate windowEnd = trip.getTripDate().plusDays(1);
        List<Trip> existingTrips = tripRepository.findCandidateOverlapsForDriver(newDriverId, windowStart, windowEnd, TripStatus.CANCELLED);
        assignmentValidator.validateDriverNoOverlap(newDriver, trip.getDepartureAt(), trip.getArrivalAt(), existingTrips, trip.getId(), bufferMinutes);

        Driver oldDriver = trip.getDriver();
        trip.reassignDriver(newDriver);

        Trip saved = tripRepository.save(trip);
        auditService.record(actorUserId, "REASSIGN_DRIVER", "Trip", saved.getId(),
                "Reassigned driver from " + oldDriver.getFullName() + " to " + newDriver.getFullName());
        eventPublisher.publishEvent(new DriverAssignedEvent(newDriverId, saved.getId(), saved.getRoute().getCode(), saved.getDepartureAt()));
        log.info("Trip {} driver reassigned to {}", tripId, newDriver.getFullName());
        return saved;
    }

    public Trip cancelTrip(Long tripId, String reason, Long actorUserId) {
        Trip trip = getRequiredTrip(tripId);
        if (trip.isCancelled()) {
            throw new ConflictException("Trip is already cancelled");
        }
        if (trip.isCompleted() || trip.isDeparted()) {
            throw new ValidationException("Cannot cancel trip that has already departed or completed");
        }

        TripStatus previous = trip.getStatus();
        trip.changeStatus(TripStatus.CANCELLED);
        Trip saved = tripRepository.save(trip);

        // Cancel all confirmed bookings with 100% operator refund and notify passengers
        if (cancellationService != null) {
            cancellationService.cancelAllForTrip(saved);
        }

        eventPublisher.publishEvent(new TripStatusChangedEvent(saved.getId(), previous, TripStatus.CANCELLED, saved.getRoute().getCode()));
        auditService.record(actorUserId, "CANCEL", "Trip", saved.getId(),
                "Cancelled trip on route " + trip.getRoute().getCode() + ". Reason: " + reason);
        log.info("Trip {} cancelled. Reason: {}", tripId, reason);
        return saved;
    }

    public Trip changeDriverTripStatus(Long tripId, TripStatus nextStatus, Long driverUserId) {
        Trip trip = getRequiredTrip(tripId);

        // Ownership check: driver must be assigned to this trip
        if (!trip.getDriver().getId().equals(driverUserId)) {
            throw new AccessDeniedToResourceException("Driver is not assigned to trip ID: " + tripId);
        }

        TripStatus previous = trip.getStatus();
        trip.changeStatus(nextStatus);
        Trip saved = tripRepository.save(trip);

        eventPublisher.publishEvent(new TripStatusChangedEvent(saved.getId(), previous, nextStatus, saved.getRoute().getCode()));
        auditService.record(driverUserId, "STATUS_CHANGE", "Trip", saved.getId(),
                "Driver " + trip.getDriver().getFullName() + " changed status from " + previous + " to " + nextStatus);
        log.info("Trip {} status advanced from {} to {} by driver {}", tripId, previous, nextStatus, driverUserId);
        return saved;
    }
}
