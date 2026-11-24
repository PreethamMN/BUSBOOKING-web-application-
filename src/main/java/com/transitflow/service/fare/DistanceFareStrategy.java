package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Strategy: Standard distance-based fare calculation algorithm.
 * Distance fare = Distance × Base Rate × Category Multiplier.
 */
public class DistanceFareStrategy implements FareStrategy {

    @Override
    public FareBreakdown calculate(FareContext ctx) {
        BigDecimal distance = ctx.distanceKm() != null ? ctx.distanceKm() : BigDecimal.ZERO;
        BigDecimal baseRate = ctx.rule().getBaseRatePerKm();
        BigDecimal multiplier = ctx.rule().getCategoryMultiplier();
        BigDecimal minFare = ctx.rule().getMinimumFare();
        int seats = Math.max(1, ctx.seats());

        List<FareComponent> components = new ArrayList<>();

        // 1. Base distance amount = distance * baseRate
        BigDecimal baseAmount = Money.multiply(distance, baseRate);
        components.add(new BaseFare("Base rate (" + distance + " km @ ₹" + baseRate + "/km)", baseAmount));

        // 2. Category multiplier adjustment = (baseAmount * multiplier) - baseAmount
        BigDecimal totalDistanceFare = Money.multiply(baseAmount, multiplier);
        BigDecimal categoryDiff = Money.subtract(totalDistanceFare, baseAmount);

        if (categoryDiff.compareTo(BigDecimal.ZERO) > 0) {
            components.add(new CategoryAdjustment(
                    "Vehicle class adjustment (" + ctx.category().getDisplayName() + " ×" + multiplier + ")",
                    categoryDiff
            ));
        }

        // 3. Minimum fare enforcement
        BigDecimal perSeat = totalDistanceFare;
        if (perSeat.compareTo(minFare) < 0) {
            BigDecimal minDiff = Money.subtract(minFare, perSeat);
            components.add(new CategoryAdjustment("Minimum fare adjustment", minDiff));
            perSeat = minFare;
        }

        BigDecimal total = Money.multiply(perSeat, seats);
        return new FareBreakdown(components, perSeat, seats, total);
    }
}
