package com.transitflow.dto.report;

import java.math.BigDecimal;

/**
 * Passenger travel engagement and spending row record.
 */
public record PassengerActivityRow(
        Long passengerId,
        String passengerName,
        String email,
        Long totalBookings,
        BigDecimal totalSpent
) {
}
