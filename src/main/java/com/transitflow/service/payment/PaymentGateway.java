package com.transitflow.service.payment;

/**
 * Gateway adapter interface for payment processor integration.
 */
public interface PaymentGateway {

    PaymentResult charge(PaymentRequest request);
}
