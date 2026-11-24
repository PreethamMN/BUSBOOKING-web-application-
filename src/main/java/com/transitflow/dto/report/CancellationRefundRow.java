package com.transitflow.dto.report;

import com.transitflow.domain.enums.RefundStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cancellation breakdown and refund status row record.
 */
public record CancellationRefundRow(
        String bookingReference,
        LocalDate cancelledDate,
        String reason,
        BigDecimal refundAmount,
        RefundStatus refundStatus
) {
}
