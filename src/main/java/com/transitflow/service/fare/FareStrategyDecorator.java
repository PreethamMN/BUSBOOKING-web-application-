package com.transitflow.service.fare;

import java.util.Objects;

/**
 * Design Pattern: Decorator Pattern per PRD §9.2.
 * Abstract decorator for dynamically wrapping additional fare adjustments and fees around a FareStrategy.
 */
public abstract class FareStrategyDecorator implements FareStrategy {

    protected final FareStrategy delegate;

    protected FareStrategyDecorator(FareStrategy delegate) {
        this.delegate = Objects.requireNonNull(delegate, "Delegate fare strategy is required");
    }

    @Override
    public FareBreakdown calculate(FareContext ctx) {
        return delegate.calculate(ctx);
    }
}
