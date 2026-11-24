package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Decorator applying a percentage-based discount to the quoted fare.
 */
public class DiscountDecorator extends FareStrategyDecorator {

    private final BigDecimal percentage;

    public DiscountDecorator(FareStrategy delegate, BigDecimal percentage) {
        super(delegate);
        this.percentage = percentage != null ? percentage : BigDecimal.ZERO;
    }

    @Override
    public FareBreakdown calculate(FareContext ctx) {
        FareBreakdown inner = delegate.calculate(ctx);

        if (percentage.compareTo(BigDecimal.ZERO) <= 0) {
            return inner;
        }

        BigDecimal discountFraction = percentage.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal discountPerSeat = Money.multiply(inner.perSeat(), discountFraction);

        List<FareComponent> updatedComponents = new ArrayList<>(inner.components());
        updatedComponents.add(new Discount("Promotional discount (" + percentage + "%)", discountPerSeat));

        BigDecimal perSeat = Money.subtract(inner.perSeat(), discountPerSeat);
        BigDecimal total = Money.multiply(perSeat, inner.seats());

        return new FareBreakdown(updatedComponents, perSeat, inner.seats(), total);
    }
}
