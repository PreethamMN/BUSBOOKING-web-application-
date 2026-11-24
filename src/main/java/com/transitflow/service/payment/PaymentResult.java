package com.transitflow.service.payment;

import java.math.BigDecimal;

/**
 * OOP: Sealed Hierarchy & Pattern Matching per PRD §9.2 and §9.3.
 * Represents exhaustive outcomes of payment gateway charges.
 */
public sealed interface PaymentResult permits PaymentResult.PaymentSuccess, PaymentResult.PaymentFailure, PaymentResult.PaymentPending {

    record PaymentSuccess(String reference, BigDecimal amount) implements PaymentResult {}

    record PaymentFailure(String reason) implements PaymentResult {}

    record PaymentPending(String reference) implements PaymentResult {}
}
