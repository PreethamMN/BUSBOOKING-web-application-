package com.transitflow.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * KPI and operational metrics aggregated for the Administrator Dashboard per PRD §6.13.
 */
public record DashboardMetrics(
        long totalPassengers,
        long totalBuses,
        long operationalBuses,
        long activeDrivers,
        long totalRoutes,
        long tripsScheduledToday,
        long bookingsToday,
        long cancellationsToday,
        long bookingsThisMonth,
        long cancellationsThisMonth,
        BigDecimal revenueToday,
        BigDecimal revenueThisMonth,
        double seatOccupancyPercentage,
        long licencesExpiringWithin30Days,
        List<RouteBookingCount> top5Routes
) {
}
