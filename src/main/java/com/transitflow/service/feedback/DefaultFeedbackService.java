package com.transitflow.service.feedback;

import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Feedback;
import com.transitflow.dto.BusRatingDto;
import com.transitflow.dto.FeedbackSummary;
import com.transitflow.dto.RouteRatingDto;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.FeedbackRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Default feedback service enforcing Rule 18 (completed trips only, confirmed bookings only, once per booking)
 * and computing aggregates via both JPQL AVG and Java Streams groupingBy/averagingInt.
 */
@Service
@Transactional
public class DefaultFeedbackService implements FeedbackService {

    private static final Logger log = LoggerFactory.getLogger(DefaultFeedbackService.class);

    private final FeedbackRepository feedbackRepository;
    private final BookingRepository bookingRepository;
    private final AuditService auditService;

    public DefaultFeedbackService(FeedbackRepository feedbackRepository,
                                  BookingRepository bookingRepository,
                                  AuditService auditService) {
        this.feedbackRepository = feedbackRepository;
        this.bookingRepository = bookingRepository;
        this.auditService = auditService;
    }

    @Override
    public Feedback submitFeedback(String bookingReference, int rating, String comment, Long passengerUserId) {
        Booking booking = bookingRepository.findByReference(bookingReference)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with reference: " + bookingReference));

        // Ownership verification
        if (!booking.getPassenger().getId().equals(passengerUserId)) {
            throw new AccessDeniedToResourceException("Access denied: You do not own booking " + bookingReference);
        }

        // Rule 18: Only confirmed bookings
        if (!booking.isConfirmed()) {
            throw new ValidationException("Feedback can only be submitted for confirmed bookings");
        }

        // Rule 18: Only completed trips
        if (booking.getTrip().getStatus() != TripStatus.COMPLETED) {
            throw new ValidationException("Feedback can only be submitted for completed journeys");
        }

        // Rule 18: Once per booking
        if (feedbackRepository.existsByBookingId(booking.getId())) {
            throw new ConflictException("Feedback has already been submitted for booking " + bookingReference);
        }

        Feedback feedback = new Feedback(booking, rating, comment);
        Feedback saved = feedbackRepository.save(feedback);

        auditService.record(passengerUserId, "SUBMIT_FEEDBACK", "Feedback", saved.getId(),
                "Submitted rating " + rating + "/5 for booking " + bookingReference);
        log.info("Passenger {} submitted feedback for booking {} (Rating: {})", passengerUserId, bookingReference, rating);

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Feedback> getFeedbackForBooking(String bookingReference) {
        return feedbackRepository.findByBookingReference(bookingReference);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Feedback> getFeedbackForRoute(Long routeId) {
        return feedbackRepository.findByRouteId(routeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Feedback> getFeedbackForBus(Long busId) {
        return feedbackRepository.findByBusId(busId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Feedback> listRecentFeedback() {
        return feedbackRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackSummary getSummary() {
        // 1. Route ratings via SQL / JPQL AVG projection
        List<RouteRatingDto> routeRatings = feedbackRepository.findAverageRatingPerRoute();

        // 2. Bus ratings via Java Streams groupingBy and averagingInt
        List<Feedback> allFeedbacks = feedbackRepository.findAll();
        Map<Long, List<Feedback>> byBus = allFeedbacks.stream()
                .collect(Collectors.groupingBy(f -> f.getBus().getId()));

        List<BusRatingDto> busRatings = byBus.entrySet().stream()
                .map(entry -> {
                    Long busId = entry.getKey();
                    List<Feedback> feedbackList = entry.getValue();
                    double avg = feedbackList.stream()
                            .collect(Collectors.averagingInt(Feedback::getRating));
                    String regNumber = feedbackList.get(0).getBus().getRegistrationNumber();
                    double roundedAvg = Math.round(avg * 100.0) / 100.0;
                    return new BusRatingDto(busId, regNumber, roundedAvg, (long) feedbackList.size());
                })
                .sorted(Comparator.comparing(BusRatingDto::registrationNumber))
                .toList();

        return new FeedbackSummary(routeRatings, busRatings);
    }
}
