package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Feedback;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.report.RoutePerformanceRow;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.FeedbackRepository;
import com.transitflow.repository.RouteRepository;
import com.transitflow.repository.TripRepository;
import com.transitflow.service.report.AbstractReportGenerator;
import com.transitflow.service.report.ReportFilter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Report generator compiling route level booking volume, seat occupancy %, revenue, and review ratings.
 */
@Component
public class RoutePerformanceReportGenerator extends AbstractReportGenerator<RoutePerformanceRow> {

    private final RouteRepository routeRepository;
    private final BookingRepository bookingRepository;
    private final TripRepository tripRepository;
    private final FeedbackRepository feedbackRepository;

    public RoutePerformanceReportGenerator(RouteRepository routeRepository,
                                           BookingRepository bookingRepository,
                                           TripRepository tripRepository,
                                           FeedbackRepository feedbackRepository) {
        this.routeRepository = routeRepository;
        this.bookingRepository = bookingRepository;
        this.tripRepository = tripRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.ROUTE_PERFORMANCE;
    }

    @Override
    public String reportTitle() {
        return "Route Performance & Demand";
    }

    @Override
    public String reportDescription() {
        return "Analysis of route bookings, seat occupancy percentage, revenue, and customer ratings.";
    }

    @Override
    public List<String> columns() {
        return List.of("Route Code", "Route Name", "Bookings", "Occupancy %", "Revenue (INR)", "Average Rating");
    }

    @Override
    public List<String> extractRowValues(RoutePerformanceRow row) {
        return List.of(
                row.routeCode(),
                row.routeName(),
                String.valueOf(row.totalBookings()),
                String.format("%.1f%%", row.occupancyPercentage()),
                row.totalRevenue().toPlainString(),
                String.format("%.2f", row.averageRating())
        );
    }

    @Override
    protected List<RoutePerformanceRow> fetch(ReportFilter filter) {
        LocalDateTime start = filter.startDate() != null ? filter.startDate().atStartOfDay() : LocalDate.now().minusDays(30).atStartOfDay();
        LocalDateTime end = filter.endDate() != null ? filter.endDate().atTime(23, 59, 59) : LocalDate.now().atTime(23, 59, 59);

        List<Route> routes = routeRepository.findAll();
        List<Booking> bookings = bookingRepository.findByStatusAndCreatedAtBetween(BookingStatus.CONFIRMED, start, end);
        List<Trip> trips = tripRepository.findByDepartureAtBetween(start, end).stream()
                .filter(t -> t.getStatus() != TripStatus.CANCELLED)
                .toList();

        Map<Long, List<Booking>> bookingsByRoute = bookings.stream()
                .collect(Collectors.groupingBy(b -> b.getTrip().getRoute().getId()));

        Map<Long, List<Trip>> tripsByRoute = trips.stream()
                .collect(Collectors.groupingBy(t -> t.getRoute().getId()));

        return routes.stream()
                .map(route -> {
                    List<Booking> routeBookings = bookingsByRoute.getOrDefault(route.getId(), List.of());
                    List<Trip> routeTrips = tripsByRoute.getOrDefault(route.getId(), List.of());

                    long totalBookings = routeBookings.size();
                    BigDecimal totalRevenue = routeBookings.stream()
                            .map(Booking::getTotalAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    long bookedSeats = routeBookings.stream()
                            .mapToInt(b -> b.getBookingSeats().size())
                            .sum();

                    long totalCapacity = routeTrips.stream()
                            .mapToInt(t -> t.getBus().getCapacity())
                            .sum();

                    double occupancy = totalCapacity > 0 ? ((double) bookedSeats / totalCapacity) * 100.0 : 0.0;
                    double roundedOccupancy = Math.min(100.0, Math.round(occupancy * 10.0) / 10.0);

                    List<Feedback> feedbacks = feedbackRepository.findByRouteId(route.getId());
                    double avgRating = feedbacks.stream()
                            .mapToInt(Feedback::getRating)
                            .average()
                            .orElse(0.0);
                    double roundedRating = Math.round(avgRating * 100.0) / 100.0;

                    String routeName = route.getSource() + " -> " + route.getDestination();
                    return new RoutePerformanceRow(
                            route.getCode(),
                            routeName,
                            totalBookings,
                            roundedOccupancy,
                            totalRevenue,
                            roundedRating
                    );
                })
                .sorted(Comparator.comparing(RoutePerformanceRow::totalRevenue).reversed())
                .toList();
    }
}
