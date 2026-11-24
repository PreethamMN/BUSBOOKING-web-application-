package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Strategy: Short-distance fixed flat fare calculation.
 */
public class FlatFareStrategy implements FareStrategy {

    @Override
    public FareBreakdown calculate(FareContext ctx) {
        BigDecimal flatRate = ctx.rule().getFlatFareRate();
        int seats = Math.max(1, ctx.seats());

        List<FareComponent> components = new ArrayList<>();
        components.add(new BaseFare("Short-distance flat fare (" + ctx.distanceKm() + " km)", flatRate));

        BigDecimal perSeat = flatRate;
        BigDecimal total = Money.multiply(perSeat, seats);
        return new FareBreakdown(components, perSeat, seats, total);
    }
}
