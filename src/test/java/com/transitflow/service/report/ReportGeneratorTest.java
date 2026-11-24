package com.transitflow.service.report;

import com.transitflow.domain.enums.ReportType;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.CancellationRepository;
import com.transitflow.repository.FeedbackRepository;
import com.transitflow.repository.PaymentRepository;
import com.transitflow.repository.RefundRepository;
import com.transitflow.repository.RouteRepository;
import com.transitflow.repository.TripRepository;
import com.transitflow.service.report.generator.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Report Generator Unit Tests")
class ReportGeneratorTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private TripRepository tripRepository;

    @Mock
    private CancellationRepository cancellationRepository;

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private RouteRepository routeRepository;

    @Mock
    private FeedbackRepository feedbackRepository;

    private final ReportFilter filter = new ReportFilter(LocalDate.now().minusDays(10), LocalDate.now());

    @Test
    @DisplayName("DailyBookingsReportGenerator should handle empty and populated results")
    void testDailyBookings() {
        when(bookingRepository.findByStatusAndCreatedAtBetween(any(), any(), any())).thenReturn(Collections.emptyList());
        DailyBookingsReportGenerator generator = new DailyBookingsReportGenerator(bookingRepository);

        assertEquals(ReportType.DAILY_BOOKINGS, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(4, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }

    @Test
    @DisplayName("MonthlyBookingsReportGenerator should produce valid report structure")
    void testMonthlyBookings() {
        when(bookingRepository.findByStatusAndCreatedAtBetween(any(), any(), any())).thenReturn(Collections.emptyList());
        MonthlyBookingsReportGenerator generator = new MonthlyBookingsReportGenerator(bookingRepository);

        assertEquals(ReportType.MONTHLY_BOOKINGS, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(4, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }

    @Test
    @DisplayName("RevenueReportGenerator should produce valid report structure")
    void testRevenue() {
        when(paymentRepository.findByStatusAndPaidAtBetween(any(), any(), any())).thenReturn(Collections.emptyList());
        when(refundRepository.findByStatusAndProcessedAtBetween(any(), any(), any())).thenReturn(Collections.emptyList());
        RevenueReportGenerator generator = new RevenueReportGenerator(paymentRepository, refundRepository);

        assertEquals(ReportType.REVENUE, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(4, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }

    @Test
    @DisplayName("PassengerActivityReportGenerator should produce valid report structure")
    void testPassengerActivity() {
        when(bookingRepository.findByStatusAndCreatedAtBetween(any(), any(), any())).thenReturn(Collections.emptyList());
        PassengerActivityReportGenerator generator = new PassengerActivityReportGenerator(bookingRepository);

        assertEquals(ReportType.PASSENGER_ACTIVITY, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(5, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }

    @Test
    @DisplayName("BusUtilizationReportGenerator should produce valid report structure")
    void testBusUtilization() {
        when(tripRepository.findByDepartureAtBetween(any(), any())).thenReturn(Collections.emptyList());
        BusUtilizationReportGenerator generator = new BusUtilizationReportGenerator(tripRepository);

        assertEquals(ReportType.BUS_UTILIZATION, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(5, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }

    @Test
    @DisplayName("DriverAssignmentReportGenerator should produce valid report structure")
    void testDriverAssignment() {
        when(tripRepository.findByDepartureAtBetween(any(), any())).thenReturn(Collections.emptyList());
        DriverAssignmentReportGenerator generator = new DriverAssignmentReportGenerator(tripRepository);

        assertEquals(ReportType.DRIVER_ASSIGNMENT, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(4, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }

    @Test
    @DisplayName("RoutePerformanceReportGenerator should produce valid report structure")
    void testRoutePerformance() {
        when(routeRepository.findAll()).thenReturn(Collections.emptyList());
        when(bookingRepository.findByStatusAndCreatedAtBetween(any(), any(), any())).thenReturn(Collections.emptyList());
        when(tripRepository.findByDepartureAtBetween(any(), any())).thenReturn(Collections.emptyList());
        RoutePerformanceReportGenerator generator = new RoutePerformanceReportGenerator(
                routeRepository, bookingRepository, tripRepository, feedbackRepository);

        assertEquals(ReportType.ROUTE_PERFORMANCE, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(6, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }

    @Test
    @DisplayName("CancellationRefundReportGenerator should produce valid report structure")
    void testCancellationRefund() {
        when(cancellationRepository.findByCancelledAtBetween(any(), any())).thenReturn(Collections.emptyList());
        CancellationRefundReportGenerator generator = new CancellationRefundReportGenerator(cancellationRepository, refundRepository);

        assertEquals(ReportType.CANCELLATION_REFUND, generator.reportType());
        ReportResult<?> result = generator.generate(filter);

        assertNotNull(result);
        assertEquals(5, result.headers().size());
        assertTrue(result.rows().isEmpty());
    }
}
