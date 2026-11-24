package com.transitflow.service.cancellation;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.*;
import com.transitflow.repository.CancellationRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CancellationPolicyTest {

    @Mock
    private CancellationRuleRepository cancellationRuleRepository;

    private TimeBasedCancellationPolicy timeBasedPolicy;
    private OperatorCancellationPolicy operatorPolicy;

    private final LocalDateTime now = LocalDateTime.of(2026, 12, 1, 10, 0);
    private Passenger passenger;
    private Route route;
    private Bus bus;
    private Driver driver;

    @BeforeEach
    void setUp() {
        timeBasedPolicy = new TimeBasedCancellationPolicy(cancellationRuleRepository);
        operatorPolicy = new OperatorCancellationPolicy();

        passenger = new Passenger("Test Passenger", "p@example.com", "pwd", "PC-TEST", "9876543210");
        route = new Route("BLR-MYS", "Bangalore", "Mysore", new BigDecimal("145.00"), 180);
        bus = new Bus("KA-01-TEST-12", BusCategory.AC, 40, 4, "WiFi");
        driver = new Driver("Test Driver", "d@example.com", "pwd", "9876543211", "DL-001", LocalDate.now().plusYears(1));

        List<CancellationRule> rules = List.of(
                new CancellationRule(24, null, new BigDecimal("90.00"), ">= 24h: 90% refund"),
                new CancellationRule(2, 24, new BigDecimal("50.00"), "2-24h: 50% refund"),
                new CancellationRule(0, 2, new BigDecimal("0.00"), "< 2h: 0% refund")
        );
        org.mockito.Mockito.lenient().when(cancellationRuleRepository.findByActiveTrueOrderByMinHoursBeforeDepartureDesc()).thenReturn(rules);
    }

    private Booking createBooking(LocalDateTime departureAt) {
        LocalDate date = departureAt.toLocalDate();
        Trip trip = new Trip(null, route, bus, driver, date, departureAt, departureAt.plusHours(3));
        return new Booking("TF-TEST12", passenger, trip, new BigDecimal("1000.00"), null);
    }

    @Test
    @DisplayName("Policy boundary: exactly 24 hours before departure gives 90% refund")
    void testExactly24HoursBeforeDeparture() {
        Booking booking = createBooking(now.plusHours(24));

        CancellationQuote quote = timeBasedPolicy.quote(booking, now);

        assertThat(quote.allowed()).isTrue();
        assertThat(quote.refundAmount()).isEqualByComparingTo(new BigDecimal("900.00"));
        assertThat(quote.chargeAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("Policy boundary: 24 hours and 1 minute before departure gives 90% refund")
    void testMoreThan24HoursBeforeDeparture() {
        Booking booking = createBooking(now.plusHours(24).plusMinutes(1));

        CancellationQuote quote = timeBasedPolicy.quote(booking, now);

        assertThat(quote.allowed()).isTrue();
        assertThat(quote.refundAmount()).isEqualByComparingTo(new BigDecimal("900.00"));
        assertThat(quote.chargeAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("Policy boundary: 23 hours 59 minutes before departure gives 50% refund")
    void testJustUnder24HoursBeforeDeparture() {
        Booking booking = createBooking(now.plusHours(23).plusMinutes(59));

        CancellationQuote quote = timeBasedPolicy.quote(booking, now);

        assertThat(quote.allowed()).isTrue();
        assertThat(quote.refundAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(quote.chargeAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
    }

    @Test
    @DisplayName("Policy boundary: exactly 2 hours before departure gives 50% refund")
    void testExactly2HoursBeforeDeparture() {
        Booking booking = createBooking(now.plusHours(2));

        CancellationQuote quote = timeBasedPolicy.quote(booking, now);

        assertThat(quote.allowed()).isTrue();
        assertThat(quote.refundAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(quote.chargeAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
    }

    @Test
    @DisplayName("Policy boundary: 1 hour 59 minutes before departure is rejected (0% refund)")
    void testUnder2HoursBeforeDeparture() {
        Booking booking = createBooking(now.plusHours(1).plusMinutes(59));

        CancellationQuote quote = timeBasedPolicy.quote(booking, now);

        assertThat(quote.allowed()).isFalse();
        assertThat(quote.refundAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(quote.chargeAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));
    }

    @Test
    @DisplayName("Operator cancellation policy always returns 100% refund")
    void testOperatorCancellationPolicy() {
        Booking booking = createBooking(now.plusHours(1));
        CancellationQuote quote = operatorPolicy.quote(booking, now);

        assertThat(quote.allowed()).isTrue();
        assertThat(quote.refundAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(quote.chargeAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
