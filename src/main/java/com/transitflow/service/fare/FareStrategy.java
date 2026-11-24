package com.transitflow.service.fare;

/**
 * Design Pattern: Strategy Pattern per PRD §9.2.
 * Calculates journey fare using interchangeable calculation algorithms.
 */
public interface FareStrategy {

    FareBreakdown calculate(FareContext ctx);
}
