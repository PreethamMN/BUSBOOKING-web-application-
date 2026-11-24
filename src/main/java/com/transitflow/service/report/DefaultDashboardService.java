package com.transitflow.service.report;

import com.transitflow.domain.enums.BusStatus;
import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.enums.RefundStatus;
import com.transitflow.dto.DashboardMetrics;
import com.transitflow.dto.RouteBookingCount;
import com.transitflow.repository.*;
import com.transitflow.util.Money;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service aggregating core operational, fleet, and financial metrics per PRD §6.13.
 */
@Service
@Transactional(readOnly = true)
public class DefaultDashboardService implements DashboardService {

    private final PassengerRepository passengerRepository;
    private final BusRepository busRepository;
    private final DriverRepository driverRepository;
    private final RouteRepository routeRepository;
    private final TripRepository tripRepository;
    private final TripSeatRepository tripSeatRepository;
    private final BookingRepository bookingRepository;
    private final CancellationRepository cancellationRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final Clock clock;

    public DefaultDashboardService(PassengerRepository passengerRepository,
                                   BusRepository busRepository,
                                   DriverRepository driverRepository,
                                   RouteRepository routeRepository,
                                   TripRepository tripRepository,
                                   TripSeatRepository tripSeatRepository,
                                   BookingRepository bookingRepository,
                                   CancellationRepository cancellationRepository,
                                   PaymentRepository paymentRepository,
                                   RefundRepository refundRepository,
                                   Clock clock) {
        this.passengerRepository = passengerRepository;
        this.busRepository = busRepository;
        this.driverRepository = driverRepository;
        this.routeRepository = routeRepository;
        this.tripRepository = tripRepository;
        this.tripSeatRepository = tripSeatRepository;
        this.bookingRepository = bookingRepository;
        this.cancellationRepository = cancellationRepository;
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.clock = clock;
    }

    @Override
    public DashboardMetrics getMetrics() {
        LocalDate today = LocalDate.now(clock);
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime startOfMonth = today.withDayOfMonth(1).atStartOfDay();

        long totalPassengers = passengerRepository.count();
        long totalBuses = busRepository.count();
        long operationalBuses = busRepository.countByStatus(BusStatus.OPERATIONAL);
        long activeDrivers = driverRepository.countByAvailability(DriverAvailability.AVAILABLE);
        long totalRoutes = routeRepository.count();
        long tripsToday = tripRepository.countByTripDate(today);

        long bookingsToday = bookingRepository.countBookingsSince(startOfToday);
        long cancellationsToday = cancellationRepository.countCancellationsSince(startOfToday);

        long bookingsThisMonth = bookingRepository.countBookingsSince(startOfMonth);
        long cancellationsThisMonth = cancellationRepository.countCancellationsSince(startOfMonth);

        BigDecimal grossToday = paymentRepository.sumSuccessfulPaymentsSince(startOfToday);
        BigDecimal refundsToday = refundRepository.sumProcessedRefundsSince(RefundStatus.PROCESSED, startOfToday);
        BigDecimal revenueToday = Money.of(grossToday.subtract(refundsToday));

        BigDecimal grossMonth = paymentRepository.sumSuccessfulPaymentsSince(startOfMonth);
        BigDecimal refundsMonth = refundRepository.sumProcessedRefundsSince(RefundStatus.PROCESSED, startOfMonth);
        BigDecimal revenueMonth = Money.of(grossMonth.subtract(refundsMonth));

        long totalSeats = tripSeatRepository.countSeatsOnCompletedAndDepartedTrips();
        long bookedSeats = tripSeatRepository.countBookedSeatsOnCompletedAndDepartedTrips();
        double seatOccupancyPercentage = totalSeats > 0
                ? Math.round((double) bookedSeats * 10000.0 / totalSeats) / 100.0
                : 0.0;

        long licencesExpiringWithin30Days = driverRepository.countByLicenceExpiryBetween(today, today.plusDays(30));
        List<RouteBookingCount> top5Routes = bookingRepository.findTopRoutes(PageRequest.of(0, 5));

        return new DashboardMetrics(
                totalPassengers,
                totalBuses,
                operationalBuses,
                activeDrivers,
                totalRoutes,
                tripsToday,
                bookingsToday,
                cancellationsToday,
                bookingsThisMonth,
                cancellationsThisMonth,
                revenueToday,
                revenueMonth,
                seatOccupancyPercentage,
                licencesExpiringWithin30Days,
                top5Routes
        );
    }
}
