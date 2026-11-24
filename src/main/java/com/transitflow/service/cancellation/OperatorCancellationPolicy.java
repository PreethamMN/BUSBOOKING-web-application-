package com.transitflow.service.cancellation;

import com.transitflow.domain.model.Booking;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Strategy implementation of CancellationPolicy applying full 100% refund when trips are cancelled by the operator.
 * Demonstrates Strategy Pattern per PRD §6.10 and §14 Rule 9.
 */
@Component
public class OperatorCancellationPolicy implements CancellationPolicy {

    @Override
    public CancellationQuote quote(Booking booking, LocalDateTime now) {
        return new CancellationQuote(
                true,
                booking.getTotalAmount(),
                BigDecimal.ZERO.setScale(2),
                "Trip cancelled by operator: 100% full refund"
        );
    }
}
