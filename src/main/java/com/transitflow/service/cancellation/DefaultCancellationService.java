package com.transitflow.service.cancellation;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.RefundStatus;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.*;
import com.transitflow.event.BookingCancelledEvent;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.CancellationRepository;
import com.transitflow.repository.CancellationRuleRepository;
import com.transitflow.repository.RefundRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service managing cancellation quotes, execution, seat release, and operator-initiated mass cancellations.
 * Demonstrates Strategy Pattern, Encapsulation, and Application Events per PRD §6.10, §9.2, and §14 Rule 8/9.
 */
@Service
@Transactional
public class DefaultCancellationService implements CancellationService {

    private static final Logger log = LoggerFactory.getLogger(DefaultCancellationService.class);

    private final BookingRepository bookingRepository;
    private final CancellationRepository cancellationRepository;
    private final RefundRepository refundRepository;
    private final CancellationRuleRepository cancellationRuleRepository;
    private final TimeBasedCancellationPolicy timeBasedCancellationPolicy;
    private final OperatorCancellationPolicy operatorCancellationPolicy;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditService auditService;
    private final Clock clock;

    public DefaultCancellationService(BookingRepository bookingRepository,
                                      CancellationRepository cancellationRepository,
                                      RefundRepository refundRepository,
                                      CancellationRuleRepository cancellationRuleRepository,
                                      TimeBasedCancellationPolicy timeBasedCancellationPolicy,
                                      OperatorCancellationPolicy operatorCancellationPolicy,
                                      ApplicationEventPublisher eventPublisher,
                                      AuditService auditService,
                                      Clock clock) {
        this.bookingRepository = bookingRepository;
        this.cancellationRepository = cancellationRepository;
        this.refundRepository = refundRepository;
        this.cancellationRuleRepository = cancellationRuleRepository;
        this.timeBasedCancellationPolicy = timeBasedCancellationPolicy;
        this.operatorCancellationPolicy = operatorCancellationPolicy;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public CancellationQuote quote(String reference, User user) {
        Booking booking = getRequiredBooking(reference);
        validateOwnershipOrAdmin(booking, user);

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ValidationException("Only confirmed bookings can be quoted for cancellation. Current status: " + booking.getStatus());
        }

        LocalDateTime now = LocalDateTime.now(clock);
        return timeBasedCancellationPolicy.quote(booking, now);
    }

    @Override
    public Cancellation cancel(String reference, String reason, User user) {
        Booking booking = getRequiredBooking(reference);
        validateOwnershipOrAdmin(booking, user);

        if (booking.getStatus() == BookingStatus.CANCELLED || cancellationRepository.existsByBookingId(booking.getId())) {
            throw new ConflictException("Booking " + reference + " is already cancelled");
        }

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ValidationException("Only confirmed bookings can be cancelled. Current status: " + booking.getStatus());
        }

        LocalDateTime now = LocalDateTime.now(clock);
        CancellationQuote quote = timeBasedCancellationPolicy.quote(booking, now);

        if (!quote.allowed()) {
            throw new ValidationException("Cancellation rejected: " + quote.reason());
        }

        // Cancel booking
        booking.cancel();

        // Rule 8: Cancelled bookings release their seats
        for (BookingSeat bs : booking.getBookingSeats()) {
            if (bs.getTripSeat() != null) {
                bs.getTripSeat().release();
            }
        }
        bookingRepository.save(booking);

        // Record cancellation
        Cancellation cancellation = new Cancellation(
                booking,
                user,
                reason != null && !reason.isBlank() ? reason : "Passenger requested cancellation",
                booking.getTotalAmount(),
                quote.refundAmount(),
                quote.chargeAmount(),
                now
        );
        Cancellation savedCancellation = cancellationRepository.save(cancellation);

        // Create pending refund if refund amount > 0
        Refund refund = new Refund(savedCancellation, booking, quote.refundAmount(), RefundStatus.PENDING, now);
        refundRepository.save(refund);

        // Publish event for observers
        eventPublisher.publishEvent(new BookingCancelledEvent(
                booking.getId(),
                booking.getReference(),
                booking.getPassenger().getId(),
                quote.refundAmount(),
                reason
        ));

        // Audit log
        auditService.record(user.getId(), "CANCEL_BOOKING", "Booking", booking.getId(),
                "Cancelled booking " + booking.getReference() + ". Refund: ₹" + quote.refundAmount() + ", Charge: ₹" + quote.chargeAmount());

        log.info("Booking {} successfully cancelled by user {} with refund ₹{}",
                booking.getReference(), user.getEmail(), quote.refundAmount());

        return savedCancellation;
    }

    @Override
    public void cancelAllForTrip(Trip trip) {
        List<Booking> bookings = bookingRepository.findByTripId(trip.getId());
        LocalDateTime now = LocalDateTime.now(clock);

        log.info("Processing operator cancellation for all {} bookings on trip {}", bookings.size(), trip.getId());

        for (Booking booking : bookings) {
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                CancellationQuote quote = operatorCancellationPolicy.quote(booking, now);

                booking.cancel();
                for (BookingSeat bs : booking.getBookingSeats()) {
                    if (bs.getTripSeat() != null) {
                        bs.getTripSeat().release();
                    }
                }
                bookingRepository.save(booking);

                User actor = trip.getDriver() != null ? trip.getDriver() : booking.getPassenger();
                Cancellation cancellation = new Cancellation(
                        booking,
                        actor,
                        "Trip cancelled by operator",
                        booking.getTotalAmount(),
                        quote.refundAmount(),
                        quote.chargeAmount(),
                        now
                );
                Cancellation saved = cancellationRepository.save(cancellation);

                Refund refund = new Refund(saved, booking, quote.refundAmount(), RefundStatus.PENDING, now);
                refundRepository.save(refund);

                eventPublisher.publishEvent(new BookingCancelledEvent(
                        booking.getId(),
                        booking.getReference(),
                        booking.getPassenger().getId(),
                        quote.refundAmount(),
                        "Trip cancelled by operator: 100% full refund"
                ));
            } else if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
                booking.expire();
                for (BookingSeat bs : booking.getBookingSeats()) {
                    if (bs.getTripSeat() != null) {
                        bs.getTripSeat().release();
                    }
                }
                bookingRepository.save(booking);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<CancellationRule> listRules() {
        return cancellationRuleRepository.findAllByOrderByMinHoursBeforeDepartureDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public CancellationRule getRequiredRule(Long id) {
        return cancellationRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cancellation rule not found with ID: " + id));
    }

    @Override
    public CancellationRule updateRule(Long id, BigDecimal refundPercentage, String description, boolean active, Long actorId) {
        CancellationRule rule = getRequiredRule(id);
        rule.update(refundPercentage, description, active);
        CancellationRule saved = cancellationRuleRepository.save(rule);

        auditService.record(actorId, "UPDATE_CANCELLATION_RULE", "CancellationRule", id,
                "Updated cancellation rule " + id + ": " + refundPercentage + "% (" + description + "), active=" + active);
        log.info("Cancellation rule {} updated by user {}: {}%", id, actorId, refundPercentage);
        return saved;
    }

    private Booking getRequiredBooking(String reference) {
        return bookingRepository.findByReferenceWithDetails(reference)
                .or(() -> bookingRepository.findByReference(reference))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with reference: " + reference));
    }

    private void validateOwnershipOrAdmin(Booking booking, User user) {
        boolean isAdmin = user.getRole() == Role.TRANSPORT_ADMIN || user.getRole() == Role.SUPER_ADMIN;
        if (!isAdmin && !booking.getPassenger().getId().equals(user.getId())) {
            throw new AccessDeniedToResourceException("Access denied: You do not own booking " + booking.getReference());
        }
    }
}
