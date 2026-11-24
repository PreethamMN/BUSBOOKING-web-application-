package com.transitflow.dto.report;

import java.math.BigDecimal;

/**
 * Route level demand, seat occupancy %, revenue, and review rating row record.
 */
public record RoutePerformanceRow(
        String routeCode,
        String routeName,
        Long totalBookings,
        Double occupancyPercentage,
        BigDecimal totalRevenue,
        Double averageRating
) {
}
