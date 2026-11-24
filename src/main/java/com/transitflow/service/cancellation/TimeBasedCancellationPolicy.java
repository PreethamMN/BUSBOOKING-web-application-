package com.transitflow.service.cancellation;

import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.CancellationRule;
import com.transitflow.repository.CancellationRuleRepository;
import com.transitflow.util.Money;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Strategy implementation of CancellationPolicy applying dynamic database rules based on departure time remaining.
 * Demonstrates Strategy Pattern & Encapsulation per PRD §6.10 and §9.2.
 */
@Component
public class TimeBasedCancellationPolicy implements CancellationPolicy {

    private final CancellationRuleRepository cancellationRuleRepository;

    public TimeBasedCancellationPolicy(CancellationRuleRepository cancellationRuleRepository) {
        this.cancellationRuleRepository = cancellationRuleRepository;
    }

    @Override
    public CancellationQuote quote(Booking booking, LocalDateTime now) {
        LocalDateTime departure = booking.getTrip().getDepartureAt();

        if (!departure.isAfter(now)) {
            return new CancellationQuote(false, BigDecimal.ZERO.setScale(2), booking.getTotalAmount(),
                    "Trip has already departed. Cancellation is not permitted.");
        }

        // PRD §6.10: hours before departure calculation
        long minutesRemaining = Duration.between(now, departure).toMinutes();
        double hoursRemaining = minutesRemaining / 60.0;

        List<CancellationRule> rules = cancellationRuleRepository.findByActiveTrueOrderByMinHoursBeforeDepartureDesc();

        for (CancellationRule rule : rules) {
            if (rule.matches(hoursRemaining)) {
                if (rule.getRefundPercentage().compareTo(BigDecimal.ZERO) <= 0) {
                    return new CancellationQuote(false, BigDecimal.ZERO.setScale(2), booking.getTotalAmount(),
                            "Cancellations are not permitted less than " + rule.getMaxHoursBeforeDeparture() + " hours before departure.");
                }

                BigDecimal refund = Money.of(booking.getTotalAmount()
                        .multiply(rule.getRefundPercentage())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
                BigDecimal charge = Money.of(booking.getTotalAmount().subtract(refund));

                return new CancellationQuote(true, refund, charge, rule.getDescription());
            }
        }

        return new CancellationQuote(false, BigDecimal.ZERO.setScale(2), booking.getTotalAmount(),
                "No applicable cancellation rule found for " + hoursRemaining + " hours before departure.");
    }
}
