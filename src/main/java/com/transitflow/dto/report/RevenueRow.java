package com.transitflow.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Daily and period revenue breakdown row record.
 */
public record RevenueRow(
        LocalDate date,
        BigDecimal grossRevenue,
        BigDecimal refundAmount,
        BigDecimal netRevenue
) {
}
