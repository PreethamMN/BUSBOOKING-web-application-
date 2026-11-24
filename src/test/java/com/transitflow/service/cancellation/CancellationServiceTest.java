package com.transitflow.service.cancellation;

import com.transitflow.domain.enums.*;
import com.transitflow.domain.model.*;
import com.transitflow.dto.PaymentForm;
import com.transitflow.exception.ConflictException;
import com.transitflow.repository.*;
import com.transitflow.service.booking.BookingService;
import com.transitflow.service.booking.SeatService;
import com.transitflow.service.transport.TripService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class CancellationServiceTest {

    @Autowired
    private CancellationService cancellationService;

    @Autowired
    private SeatService seatService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private TripService tripService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private CancellationRepository cancellationRepository;

    @Autowired
    private RefundRepository refundRepository;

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
    private AdminRepository adminRepository;

    private Trip testTrip;
    private Passenger passengerA;
    private Passenger passengerB;
    private Admin admin;

    @BeforeEach
    void setUp() {
        Route route = routeRepository.findByCode("BLR-MYS-CANC")
                .orElseGet(() -> routeRepository.save(new Route("BLR-MYS-CANC", "Bangalore", "Mysore", new BigDecimal("145.00"), 180)));

        Bus bus = busRepository.findByRegistrationNumber("KA-01-CANC-77")
                .orElseGet(() -> busRepository.save(new Bus("KA-01-CANC-77", BusCategory.AC, 40, 4, "AC, WiFi")));

        Driver driver = driverRepository.findByLicenceNumber("DL-CANC-001")
                .orElseGet(() -> driverRepository.save(new Driver("Canc Driver", "driver.canc@example.com", "$2a$10$encPassword", "+919876543299",
                        "DL-CANC-001", LocalDate.now().plusYears(2))));

        passengerA = passengerRepository.findByEmail("pA.canc@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Passenger A", "pA.canc@example.com", "$2a$10$encPassword", "PC-CANC-A", "+919100000091")));

        passengerB = passengerRepository.findByEmail("pB.canc@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Passenger B", "pB.canc@example.com", "$2a$10$encPassword", "PC-CANC-B", "+919100000092")));

        admin = adminRepository.findByEmail("admin.canc@example.com")
                .orElseGet(() -> adminRepository.save(new Admin("Canc Admin", "admin.canc@example.com", "$2a$10$encPassword", Role.SUPER_ADMIN)));

        // Trip departing 3 days from now (> 24h away)
        LocalDate journeyDate = LocalDate.now().plusDays(3);
        testTrip = tripRepository.save(new Trip(null, route, bus, driver, journeyDate,
                journeyDate.atTime(10, 0),
                journeyDate.atTime(13, 30)));

        tripSeatRepository.save(new TripSeat(testTrip, "1A"));
        tripSeatRepository.save(new TripSeat(testTrip, "1B"));
        tripSeatRepository.save(new TripSeat(testTrip, "1C"));
    }

    @Test
    @DisplayName("Cancellation: cancels booking, releases seat, allows immediate re-booking, and creates refund")
    void testCancelReleasesSeatsAndAllowsRebooking() {
        // 1. Hold and confirm booking for seat 1A
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("1A"), passengerA);
        PaymentForm form = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());
        bookingService.pay(booking.getReference(), form, passengerA);

        Booking confirmed = bookingService.getRequiredBooking(booking.getReference());
        assertThat(confirmed.getStatus()).isEqualTo(BookingStatus.CONFIRMED);

        TripSeat seatBefore = tripSeatRepository.findByTripIdAndSeatNumber(testTrip.getId(), "1A").orElseThrow();
        assertThat(seatBefore.getStatus()).isEqualTo(SeatStatus.BOOKED);

        // 2. Cancel booking (> 24 hours away -> 90% refund)
        Cancellation cancellation = cancellationService.cancel(booking.getReference(), "Change of plans", passengerA);

        assertThat(cancellation).isNotNull();
        assertThat(cancellation.getRefundAmount()).isGreaterThan(BigDecimal.ZERO);

        Booking cancelled = bookingService.getRequiredBooking(booking.getReference());
        assertThat(cancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);

        // 3. Rule 8: Seat 1A must be released back to AVAILABLE
        TripSeat seatAfter = tripSeatRepository.findByTripIdAndSeatNumber(testTrip.getId(), "1A").orElseThrow();
        assertThat(seatAfter.getStatus()).isEqualTo(SeatStatus.AVAILABLE);

        // 4. Passenger B can now immediately hold seat 1A!
        Booking bookingB = seatService.holdSeats(testTrip.getId(), List.of("1A"), passengerB);
        assertThat(bookingB).isNotNull();
        assertThat(bookingB.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);

        // 5. Refund record created with status PENDING
        List<Refund> refunds = refundRepository.findByBookingId(booking.getId());
        assertThat(refunds).hasSize(1);
        assertThat(refunds.get(0).getStatus()).isEqualTo(RefundStatus.PENDING);
    }

    @Test
    @DisplayName("Double cancellation: cancelling an already cancelled booking is rejected")
    void testDoubleCancellationRejected() {
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("1B"), passengerA);
        PaymentForm form = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());
        bookingService.pay(booking.getReference(), form, passengerA);

        cancellationService.cancel(booking.getReference(), "First cancel", passengerA);

        assertThatThrownBy(() -> cancellationService.cancel(booking.getReference(), "Second cancel", passengerA))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already cancelled");
    }

    @Test
    @DisplayName("Operator cancellation: cancelTrip cancels all bookings with 100% full refund and releases all seats")
    void testOperatorTripCancellation() {
        // Confirmed booking for 1C
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("1C"), passengerA);
        PaymentForm form = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());
        bookingService.pay(booking.getReference(), form, passengerA);

        // Operator cancels trip
        tripService.cancelTrip(testTrip.getId(), "Technical failure on bus", admin.getId());

        Trip cancelledTrip = tripRepository.findById(testTrip.getId()).orElseThrow();
        assertThat(cancelledTrip.getStatus()).isEqualTo(TripStatus.CANCELLED);

        Booking updatedBooking = bookingService.getRequiredBooking(booking.getReference());
        assertThat(updatedBooking.getStatus()).isEqualTo(BookingStatus.CANCELLED);

        // 100% full refund
        Cancellation cancellation = cancellationRepository.findByBookingId(booking.getId()).orElseThrow();
        assertThat(cancellation.getRefundAmount()).isEqualByComparingTo(booking.getTotalAmount());
        assertThat(cancellation.getChargeAmount()).isEqualByComparingTo(BigDecimal.ZERO);

        // Seat released
        TripSeat seat1C = tripSeatRepository.findByTripIdAndSeatNumber(testTrip.getId(), "1C").orElseThrow();
        assertThat(seat1C.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
    }

    @Test
    @DisplayName("Super admin can update cancellation rule refund percentages")
    void testUpdateCancellationRule() {
        CancellationRule rule = cancellationService.listRules().get(0);
        BigDecimal newPercentage = new BigDecimal("85.00");

        cancellationService.updateRule(rule.getId(), newPercentage, "Updated rule: 85% refund", true, admin.getId());

        CancellationRule updated = cancellationService.getRequiredRule(rule.getId());
        assertThat(updated.getRefundPercentage()).isEqualByComparingTo(newPercentage);
    }
}
