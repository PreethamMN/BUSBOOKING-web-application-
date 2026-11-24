package com.transitflow.service.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Deterministic payment gateway simulation for MVP testing per PRD §6.9 and §14.
 */
@Component
@ConditionalOnProperty(name = "transitflow.payment.gateway", havingValue = "simulated", matchIfMissing = true)
public class SimulatedPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(SimulatedPaymentGateway.class);

    @Override
    public PaymentResult charge(PaymentRequest request) {
        log.info("Processing simulated payment for booking {} (amount: ₹{}, outcome: {})",
                request.reference(), request.amount(), request.simulateOutcome());

        String outcome = request.simulateOutcome() != null ? request.simulateOutcome().toUpperCase() : "SUCCESS";

        return switch (outcome) {
            case "FAIL" -> new PaymentResult.PaymentFailure("Simulated payment declined by bank (insufficient funds)");
            case "PENDING" -> new PaymentResult.PaymentPending("SIM-PEND-" + UUID.randomUUID().toString().substring(0, 8));
            default -> new PaymentResult.PaymentSuccess("SIM-PAY-" + UUID.randomUUID().toString().substring(0, 8), request.amount());
        };
    }
}
