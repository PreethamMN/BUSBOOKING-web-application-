package com.transitflow.service.fare;

import com.transitflow.domain.model.FareRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Design Pattern: Factory Pattern per PRD §9.2.
 * Instantiates the appropriate FareStrategy hierarchy with decorators based on journey distance and rules.
 */
@Component
public class FareStrategyFactory {

    public FareStrategy createStrategy(BigDecimal distanceKm, FareRule rule) {
        return createStrategy(distanceKm, rule, null);
    }

    public FareStrategy createStrategy(BigDecimal distanceKm, FareRule rule, BigDecimal discountPercentage) {
        FareStrategy strategy;
        BigDecimal threshold = rule.getFlatFareDistanceThresholdKm();

        if (distanceKm != null && threshold != null && distanceKm.compareTo(threshold) < 0) {
            strategy = new FlatFareStrategy();
        } else {
            strategy = new DistanceFareStrategy();
        }

        // Wrap reservation fee decorator
        strategy = new ReservationFeeDecorator(strategy);

        // Optionally wrap discount decorator
        if (discountPercentage != null && discountPercentage.compareTo(BigDecimal.ZERO) > 0) {
            strategy = new DiscountDecorator(strategy, discountPercentage);
        }

        return strategy;
    }
}
