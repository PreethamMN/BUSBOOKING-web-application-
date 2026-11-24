package com.transitflow.service.fare;

import java.math.BigDecimal;

/**
 * OOP: Sealed Hierarchy & Polymorphism.
 * Sealed interface representing individual line items in a fare quote per PRD §9.2 and §9.3.
 */
public sealed interface FareComponent permits BaseFare, CategoryAdjustment, Fee, Discount {

    String description();

    BigDecimal amount();
}
