package com.transitflow.dto.report;

import java.math.BigDecimal;

/**
 * Monthly bookings report row record.
 */
public record MonthlyBookingRow(
        String yearMonth,
        Long totalBookings,
        Long totalSeats,
        BigDecimal grossAmount
) {
}
