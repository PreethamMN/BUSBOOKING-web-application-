package com.transitflow.service.booking;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.BookingSeat;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.TripSeat;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.PastJourneyDateException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.exception.SeatUnavailableException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.TripRepository;
import com.transitflow.repository.TripSeatRepository;
import com.transitflow.service.fare.FareBreakdown;
import com.transitflow.service.fare.FareService;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Default implementation of SeatService managing transactional seat holds,
 * optimistic lock validation, and hold expiration windows per PRD §11.
 */
@Service
public class DefaultSeatService implements SeatService {

    private static final Logger log = LoggerFactory.getLogger(DefaultSeatService.class);

    private final TripRepository tripRepository;
    private final TripSeatRepository tripSeatRepository;
    private final BookingRepository bookingRepository;
    private final FareService fareService;
    private final ReferenceGenerator referenceGenerator;
    private final AppProperties appProperties;
    private final Clock clock;

    public DefaultSeatService(TripRepository tripRepository,
                              TripSeatRepository tripSeatRepository,
                              BookingRepository bookingRepository,
                              FareService fareService,
                              ReferenceGenerator referenceGenerator,
                              AppProperties appProperties,
                              Clock clock) {
        this.tripRepository = tripRepository;
        this.tripSeatRepository = tripSeatRepository;
        this.bookingRepository = bookingRepository;
        this.fareService = fareService;
        this.referenceGenerator = referenceGenerator;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Booking holdSeats(Long tripId, List<String> seatNumbers, Passenger passenger) {
        if (seatNumbers == null || seatNumbers.isEmpty()) {
            throw new ValidationException("At least one seat must be selected");
        }

        int maxSeats = appProperties.booking().maxSeatsPerBooking();
        if (seatNumbers.size() > maxSeats) {
            throw new ValidationException("Cannot select more than " + maxSeats + " seats in a single booking");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        Trip trip = tripRepository.findByIdWithDetails(tripId)
                .or(() -> tripRepository.findById(tripId))
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with ID: " + tripId));

        if (trip.isCancelled()) {
            throw new ConflictException("Trip has been cancelled and cannot be booked");
        }
        if (!trip.getDepartureAt().isAfter(now)) {
            throw new PastJourneyDateException("Trip has already departed or is currently departing");
        }

        try {
            // Load requested trip seats
            List<TripSeat> requestedSeats = tripSeatRepository.findByTripIdAndSeatNumberIn(tripId, seatNumbers);
            if (requestedSeats.size() != seatNumbers.size()) {
                throw new SeatUnavailableException("One or more selected seats do not exist on this trip");
            }

            // Check availability
            for (TripSeat seat : requestedSeats) {
                if (!seat.isAvailableAt(now)) {
                    throw new SeatUnavailableException("Seat " + seat.getSeatNumber() + " is already booked or held");
                }
            }

            // Price calculation snapshot
            FareBreakdown fareBreakdown = fareService.quote(trip, seatNumbers.size());

            // Generate unique booking reference
            String reference;
            do {
                reference = referenceGenerator.generate();
            } while (bookingRepository.existsByReference(reference));

            int holdMinutes = appProperties.booking().holdMinutes();
            LocalDateTime holdExpiresAt = now.plusMinutes(holdMinutes);

            Booking booking = new Booking(reference, passenger, trip, fareBreakdown.total(), holdExpiresAt);

            for (TripSeat seat : requestedSeats) {
                BookingSeat bookingSeat = new BookingSeat(booking, seat, seat.getSeatNumber(), fareBreakdown.perSeat());
                booking.addSeat(bookingSeat);
            }

            Booking savedBooking = bookingRepository.save(booking);

            for (TripSeat seat : requestedSeats) {
                seat.hold(savedBooking.getId(), holdExpiresAt);
            }
            tripSeatRepository.saveAllAndFlush(requestedSeats);

            log.info("Held {} seats on trip {} under booking ref {} expiring at {}",
                    seatNumbers.size(), tripId, reference, holdExpiresAt);
            return savedBooking;

        } catch (ObjectOptimisticLockingFailureException | org.springframework.dao.DataIntegrityViolationException ex) {
            log.warn("Concurrent hold conflict on trip {} for seats {}: {}", tripId, seatNumbers, ex.getMessage());
            throw new SeatUnavailableException("Seat hold conflict: One or more selected seats were just taken. Please choose another seat.");
        }
    }
}
