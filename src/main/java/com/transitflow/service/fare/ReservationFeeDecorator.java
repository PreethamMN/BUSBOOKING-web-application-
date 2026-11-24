package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Decorator adding a fixed per-seat reservation / booking fee.
 */
public class ReservationFeeDecorator extends FareStrategyDecorator {

    public ReservationFeeDecorator(FareStrategy delegate) {
        super(delegate);
    }

    @Override
    public FareBreakdown calculate(FareContext ctx) {
        FareBreakdown inner = delegate.calculate(ctx);
        BigDecimal reservationFee = ctx.rule().getReservationFee();

        if (reservationFee == null || reservationFee.compareTo(BigDecimal.ZERO) <= 0) {
            return inner;
        }

        List<FareComponent> updatedComponents = new ArrayList<>(inner.components());
        updatedComponents.add(new Fee("Seat reservation fee", reservationFee));

        BigDecimal perSeat = Money.add(inner.perSeat(), reservationFee);
        BigDecimal total = Money.multiply(perSeat, inner.seats());

        return new FareBreakdown(updatedComponents, perSeat, inner.seats(), total);
    }
}
