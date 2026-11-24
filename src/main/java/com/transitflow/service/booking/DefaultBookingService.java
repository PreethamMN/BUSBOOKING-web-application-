package com.transitflow.service.booking;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.PaymentStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.BookingSeat;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.Payment;
import com.transitflow.domain.model.Ticket;
import com.transitflow.dto.PaymentForm;
import com.transitflow.event.BookingConfirmedEvent;
import com.transitflow.event.PaymentFailedEvent;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.HoldExpiredException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.PaymentRepository;
import com.transitflow.repository.TicketRepository;
import com.transitflow.service.payment.PaymentGateway;
import com.transitflow.service.payment.PaymentRequest;
import com.transitflow.service.payment.PaymentResult;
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
import java.util.Optional;

/**
 * Default implementation of BookingService managing payment processing, seat confirmation,
 * idempotency checks, and ticket issuance per PRD §11.
 */
@Service
@Transactional
public class DefaultBookingService implements BookingService {

    private static final Logger log = LoggerFactory.getLogger(DefaultBookingService.class);

    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditService auditService;
    private final Clock clock;

    public DefaultBookingService(BookingRepository bookingRepository,
                                 TicketRepository ticketRepository,
                                 PaymentRepository paymentRepository,
                                 PaymentGateway paymentGateway,
                                 ApplicationEventPublisher eventPublisher,
                                 AuditService auditService,
                                 Clock clock) {
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Override
    public PaymentResult pay(String reference, PaymentForm form, Passenger passenger) {
        Booking booking = getRequiredBooking(reference);

        // Ownership check
        if (!booking.getPassenger().getId().equals(passenger.getId())) {
            throw new AccessDeniedToResourceException("Access denied: You do not own booking reference " + reference);
        }

        LocalDateTime now = LocalDateTime.now(clock);

        // Idempotency check: duplicate key returns existing successful payment
        Optional<Payment> existingSuccessful = paymentRepository.findByIdempotencyKeyAndStatus(form.idempotencyKey(), PaymentStatus.SUCCESS);
        if (existingSuccessful.isPresent()) {
            Payment p = existingSuccessful.get();
            log.info("Idempotent payment match for key {}: returning existing payment", form.idempotencyKey());
            return new PaymentResult.PaymentSuccess(p.getGatewayReference(), p.getAmount());
        }

        // Hold expiry validation
        if (booking.isHoldExpired(now) || booking.getStatus() == BookingStatus.EXPIRED) {
            throw new HoldExpiredException("Seat hold expired at " + booking.getHoldExpiresAt() + ". Please reselect seats.");
        }

        PaymentRequest request = new PaymentRequest(
                booking.getReference(),
                booking.getTotalAmount(),
                form.simulateOutcome(),
                form.idempotencyKey(),
                form.method()
        );

        PaymentResult result = paymentGateway.charge(request);

        // OOP & Java 21: Pattern matching for switch with record deconstruction patterns (§9.3)
        return switch (result) {
            case PaymentResult.PaymentSuccess(String gatewayRef, BigDecimal amount) -> {
                Payment payment = new Payment(booking, amount, form.method(), PaymentStatus.SUCCESS, gatewayRef, form.idempotencyKey(), now);
                paymentRepository.save(payment);

                booking.confirm();
                for (BookingSeat bs : booking.getBookingSeats()) {
                    bs.getTripSeat().book();
                }
                bookingRepository.save(booking);

                Ticket ticket = new Ticket(booking, "TKT-" + booking.getReference(), now);
                ticketRepository.save(ticket);

                eventPublisher.publishEvent(new BookingConfirmedEvent(booking.getId(), booking.getReference(), passenger.getId()));
                auditService.record(passenger.getId(), "CONFIRM_BOOKING", "Booking", booking.getId(),
                        "Confirmed booking " + booking.getReference() + " with payment " + gatewayRef);
                log.info("Booking {} successfully paid and confirmed (Ticket: {})", booking.getReference(), ticket.getTicketNumber());
                yield result;
            }
            case PaymentResult.PaymentFailure(String reason) -> {
                Payment payment = new Payment(booking, booking.getTotalAmount(), form.method(), PaymentStatus.FAILED, null, form.idempotencyKey(), null);
                paymentRepository.save(payment);
                eventPublisher.publishEvent(new PaymentFailedEvent(passenger.getId(), booking.getReference(), reason));
                auditService.record(passenger.getId(), "PAYMENT_FAILED", "Booking", booking.getId(),
                        "Payment failed: " + reason);
                log.warn("Payment failed for booking {}: {}", booking.getReference(), reason);
                yield result;
            }
            case PaymentResult.PaymentPending(String gatewayRef) -> {
                Payment payment = new Payment(booking, booking.getTotalAmount(), form.method(), PaymentStatus.PENDING, gatewayRef, form.idempotencyKey(), null);
                paymentRepository.save(payment);
                log.info("Payment pending for booking {} (Ref: {})", booking.getReference(), gatewayRef);
                yield result;
            }
        };
    }

    @Override
    @Transactional(readOnly = true)
    public Booking getRequiredBooking(String reference) {
        return bookingRepository.findByReferenceWithDetails(reference)
                .or(() -> bookingRepository.findByReference(reference))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with reference: " + reference));
    }

    @Override
    @Transactional(readOnly = true)
    public Booking getRequiredBookingForPassenger(String reference, Long passengerId) {
        Booking booking = getRequiredBooking(reference);
        if (!booking.getPassenger().getId().equals(passengerId)) {
            throw new AccessDeniedToResourceException("Access denied: You do not own booking reference " + reference);
        }
        return booking;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> listBookingsForPassenger(Long passengerId) {
        return bookingRepository.findByPassengerIdWithDetails(passengerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Ticket getTicket(String reference) {
        return ticketRepository.findByBookingReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found for booking reference: " + reference));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> listPayments(Long bookingId) {
        return paymentRepository.findByBookingId(bookingId);
    }
}
