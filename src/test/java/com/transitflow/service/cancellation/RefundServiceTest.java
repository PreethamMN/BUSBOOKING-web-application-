package com.transitflow.service.cancellation;

import com.transitflow.domain.enums.*;
import com.transitflow.domain.model.*;
import com.transitflow.dto.PaymentForm;
import com.transitflow.repository.*;
import com.transitflow.service.booking.BookingService;
import com.transitflow.service.booking.SeatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class RefundServiceTest {

    @Autowired
    private RefundService refundService;

    @Autowired
    private CancellationService cancellationService;

    @Autowired
    private SeatService seatService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private PaymentRepository paymentRepository;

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

    private Trip testTrip;
    private Passenger passenger;

    @BeforeEach
    void setUp() {
        Route route = routeRepository.findByCode("BLR-MYS-REF")
                .orElseGet(() -> routeRepository.save(new Route("BLR-MYS-REF", "Bangalore", "Mysore", new BigDecimal("145.00"), 180)));

        Bus bus = busRepository.findByRegistrationNumber("KA-01-REF-88")
                .orElseGet(() -> busRepository.save(new Bus("KA-01-REF-88", BusCategory.AC, 40, 4, "AC, WiFi")));

        Driver driver = driverRepository.findByLicenceNumber("DL-REF-001")
                .orElseGet(() -> driverRepository.save(new Driver("Ref Driver", "driver.ref@example.com", "$2a$10$encPassword", "+919876543288",
                        "DL-REF-001", LocalDate.now().plusYears(2))));

        passenger = passengerRepository.findByEmail("pass.ref@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Passenger Ref", "pass.ref@example.com", "$2a$10$encPassword", "PC-REF-01", "+919100000088")));

        LocalDate journeyDate = LocalDate.now().plusDays(5);
        testTrip = tripRepository.save(new Trip(null, route, bus, driver, journeyDate,
                journeyDate.atTime(11, 0),
                journeyDate.atTime(14, 30)));

        tripSeatRepository.save(new TripSeat(testTrip, "1A"));
    }

    @Test
    @DisplayName("Refund processing: pending refunds are marked PROCESSED and original payment status updated to REFUNDED")
    void testRefundProcessing() {
        // Book, pay, and cancel
        Booking booking = seatService.holdSeats(testTrip.getId(), List.of("1A"), passenger);
        PaymentForm form = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());
        bookingService.pay(booking.getReference(), form, passenger);

        cancellationService.cancel(booking.getReference(), "Trip cancelled by user", passenger);

        List<Refund> pending = refundRepository.findByStatus(RefundStatus.PENDING);
        assertThat(pending).isNotEmpty();

        // Run refund processor
        int processed = refundService.processPendingRefunds();
        assertThat(processed).isGreaterThanOrEqualTo(1);

        List<Refund> refunds = refundRepository.findByBookingId(booking.getId());
        assertThat(refunds).isNotEmpty();
        Refund refund = refunds.get(0);
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.PROCESSED);
        assertThat(refund.getGatewayReference()).isNotNull().startsWith("SIM-REF-");
        assertThat(refund.getProcessedAt()).isNotNull();

        // Check that original payment is now marked REFUNDED
        Payment payment = paymentRepository.findByBookingId(booking.getId()).get(0);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }
}
