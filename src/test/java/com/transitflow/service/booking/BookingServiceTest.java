package com.transitflow.service.booking;

import com.transitflow.domain.enums.*;
import com.transitflow.domain.model.*;
import com.transitflow.dto.PaymentForm;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.HoldExpiredException;
import com.transitflow.exception.PastJourneyDateException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.*;
import com.transitflow.service.payment.PaymentResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class BookingServiceTest {

    @Autowired
    private SeatService seatService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private HoldExpiryJob holdExpiryJob;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private TripSeatRepository tripSeatRepository;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private BusRepository busRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private PassengerRepository passengerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    private Trip testTrip;
    private Passenger passengerA;
    private Passenger passengerB;

    @BeforeEach
    void setUp() {
        Route route = routeRepository.findByCode("BLR-MYS-BKT")
                .orElseGet(() -> routeRepository.save(new Route("BLR-MYS-BKT", "Bangalore", "Mysore", new BigDecimal("145.00"), 180)));

        Bus bus = busRepository.findByRegistrationNumber("KA-01-BKT-11")
                .orElseGet(() -> busRepository.save(new Bus("KA-01-BKT-11", BusCategory.AC, 40, 4, "AC, WiFi")));

        Driver driver = driverRepository.findByLicenceNumber("DL-BKT-001")
                .orElseGet(() -> driverRepository.save(new Driver("BKT Driver", "driver.bkt@example.com", "$2a$10$encPassword", "+919877777771",
                        "DL-BKT-001", LocalDate.now().plusYears(2))));

        passengerA = passengerRepository.findByEmail("pA.bkt@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Passenger A", "pA.bkt@example.com", "$2a$10$encPassword", "PC-BKT-A", "+919100000001")));

        passengerB = passengerRepository.findByEmail("pB.bkt@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Passenger B", "pB.bkt@example.com", "$2a$10$encPassword", "PC-BKT-B", "+919100000002")));

        LocalDate journeyDate = LocalDate.now().plusDays(3);
        testTrip = tripRepository.save(new Trip(null, route, bus, driver, journeyDate,
                journeyDate.atTime(9, 0),
                journeyDate.atTime(12, 30)));

        tripSeatRepository.save(new TripSeat(testTrip, "1A"));
        tripSeatRepository.save(new TripSeat(testTrip, "1B"));
        tripSeatRepository.save(new TripSeat(testTrip, "1C"));
        tripSeatRepository.save(new TripSeat(testTrip, "1D"));
        tripSeatRepository.save(new TripSeat(testTrip, "2A"));
        tripSeatRepository.save(new TripSeat(testTrip, "2B"));
        tripSeatRepository.save(new TripSeat(testTrip, "2C"));
    }

    @Test
    @DisplayName("Payment success: confirms booking, books seats, and issues ticket")
    void testPaymentSuccessConfirmsBooking() {
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("1A", "1B"), passengerA);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);

        PaymentForm form = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());
        PaymentResult result = bookingService.pay(booking.getReference(), form, passengerA);

        assertThat(result).isInstanceOf(PaymentResult.PaymentSuccess.class);

        Booking confirmedBooking = bookingService.getRequiredBooking(booking.getReference());
        assertThat(confirmedBooking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(confirmedBooking.getHoldExpiresAt()).isNull();

        Ticket ticket = bookingService.getTicket(booking.getReference());
        assertThat(ticket).isNotNull();
        assertThat(ticket.getTicketNumber()).isEqualTo("TKT-" + booking.getReference());

        TripSeat seat1A = tripSeatRepository.findByTripIdAndSeatNumber(testTrip.getId(), "1A").orElseThrow();
        assertThat(seat1A.getStatus()).isEqualTo(SeatStatus.BOOKED);
    }

    @Test
    @DisplayName("Payment failure: keeps booking in PENDING_PAYMENT status and records failure")
    void testPaymentFailureKeepsPending() {
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("1C"), passengerA);

        PaymentForm form = new PaymentForm(PaymentMethod.CARD, "FAIL", UUID.randomUUID().toString());
        PaymentResult result = bookingService.pay(booking.getReference(), form, passengerA);

        assertThat(result).isInstanceOf(PaymentResult.PaymentFailure.class);

        Booking pendingBooking = bookingService.getRequiredBooking(booking.getReference());
        assertThat(pendingBooking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);

        TripSeat seat1C = tripSeatRepository.findByTripIdAndSeatNumber(testTrip.getId(), "1C").orElseThrow();
        assertThat(seat1C.getStatus()).isEqualTo(SeatStatus.HELD);
    }

    @Test
    @DisplayName("Idempotency: duplicate key returns existing successful payment without creating a new payment")
    void testIdempotentPayment() {
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("1D"), passengerA);
        String idemKey = UUID.randomUUID().toString();

        PaymentForm form1 = new PaymentForm(PaymentMethod.UPI, "SUCCESS", idemKey);
        PaymentResult res1 = bookingService.pay(booking.getReference(), form1, passengerA);
        assertThat(res1).isInstanceOf(PaymentResult.PaymentSuccess.class);

        PaymentForm form2 = new PaymentForm(PaymentMethod.UPI, "SUCCESS", idemKey);
        PaymentResult res2 = bookingService.pay(booking.getReference(), form2, passengerA);
        assertThat(res2).isInstanceOf(PaymentResult.PaymentSuccess.class);

        List<Payment> payments = bookingService.listPayments(booking.getId());
        assertThat(payments).hasSize(1);
    }

    @Test
    @DisplayName("Hold expiry: expired holds are released by HoldExpiryJob and rejected on payment")
    void testHoldExpiryReleasesSeats() {
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("2A"), passengerA);

        // Artificially age the hold
        bookingRepository.findById(booking.getId()).ifPresent(b -> {
            try {
                java.lang.reflect.Field field = Booking.class.getDeclaredField("holdExpiresAt");
                field.setAccessible(true);
                field.set(b, java.time.LocalDateTime.now().minusMinutes(2));
                bookingRepository.save(b);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        int released = holdExpiryJob.releaseExpiredHolds();
        assertThat(released).isGreaterThanOrEqualTo(1);

        TripSeat seat = tripSeatRepository.findByTripIdAndSeatNumber(testTrip.getId(), "2A").orElseThrow();
        assertThat(seat.getStatus()).isEqualTo(SeatStatus.AVAILABLE);

        PaymentForm form = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());
        assertThatThrownBy(() -> bookingService.pay(booking.getReference(), form, passengerA))
                .isInstanceOf(HoldExpiredException.class);
    }

    @Test
    @DisplayName("Ownership: passenger B cannot view or pay passenger A's booking (throws AccessDeniedToResourceException)")
    void testOwnershipSecurity() {
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("2B"), passengerA);

        PaymentForm form = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());
        assertThatThrownBy(() -> bookingService.pay(booking.getReference(), form, passengerB))
                .isInstanceOf(AccessDeniedToResourceException.class);

        assertThatThrownBy(() -> bookingService.getRequiredBookingForPassenger(booking.getReference(), passengerB.getId()))
                .isInstanceOf(AccessDeniedToResourceException.class);
    }

    @Test
    @DisplayName("Validation: more than max seats per booking rejected")
    void testMaxSeatsExceeded() {
        List<String> tooManySeats = List.of("1A", "1B", "1C", "1D", "2A", "2B", "2C");
        assertThatThrownBy(() -> seatService.holdSeats(testTrip.getId(), tooManySeats, passengerA))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Cannot select more than");
    }

    @Test
    @DisplayName("Validation: booking cancelled trip rejected")
    void testCancelledTripRejected() {
        testTrip.changeStatus(TripStatus.CANCELLED);
        tripRepository.save(testTrip);

        assertThatThrownBy(() -> seatService.holdSeats(testTrip.getId(), List.of("2C"), passengerA))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Trip has been cancelled");
    }
}
