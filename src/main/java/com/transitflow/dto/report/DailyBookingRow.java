package com.transitflow.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Daily bookings report row record.
 */
public record DailyBookingRow(
        LocalDate date,
        Long totalBookings,
        Long totalSeats,
        BigDecimal grossAmount
) {
}
