package com.transitflow.service.payment;

import com.transitflow.domain.enums.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Razorpay Sandbox Gateway Tests")
class RazorpaySandboxGatewayTest {

    private RazorpaySandboxGateway gateway;

    @BeforeEach
    void setUp() {
        gateway = new RazorpaySandboxGateway("rzp_test_key123", "secret987");
    }

    @Test
    @DisplayName("Should successfully charge for standard outcome")
    void shouldChargeSuccessfully() {
        PaymentRequest request = new PaymentRequest("TF-BK-1001", new BigDecimal("450.00"), "SUCCESS", "idemp-1001", PaymentMethod.UPI);
        PaymentResult result = gateway.charge(request);

        assertInstanceOf(PaymentResult.PaymentSuccess.class, result);
        PaymentResult.PaymentSuccess success = (PaymentResult.PaymentSuccess) result;
        assertTrue(success.reference().startsWith("pay_"));
        assertEquals(new BigDecimal("450.00"), success.amount());
    }

    @Test
    @DisplayName("Should simulate decline when FAIL is requested")
    void shouldSimulateFailure() {
        PaymentRequest request = new PaymentRequest("TF-BK-1002", new BigDecimal("500.00"), "FAIL", "idemp-1002", PaymentMethod.CARD);
        PaymentResult result = gateway.charge(request);

        assertInstanceOf(PaymentResult.PaymentFailure.class, result);
        PaymentResult.PaymentFailure failure = (PaymentResult.PaymentFailure) result;
        assertTrue(failure.reason().contains("rejected") || failure.reason().contains("failed"));
    }

    @Test
    @DisplayName("Should simulate pending when PENDING is requested")
    void shouldSimulatePending() {
        PaymentRequest request = new PaymentRequest("TF-BK-1003", new BigDecimal("300.00"), "PENDING", "idemp-1003", PaymentMethod.NET_BANKING);
        PaymentResult result = gateway.charge(request);

        assertInstanceOf(PaymentResult.PaymentPending.class, result);
        PaymentResult.PaymentPending pending = (PaymentResult.PaymentPending) result;
        assertTrue(pending.reference().startsWith("order_"));
    }

    @Test
    @DisplayName("Should correctly compute and verify HMAC-SHA256 signature")
    void shouldVerifyHmacSha256Signature() {
        String payload = "order_12345|pay_67890";
        String secret = "super_secure_webhook_secret";

        String signature = RazorpaySandboxGateway.computeSignature(payload, secret);
        assertNotNull(signature);
        assertFalse(signature.isBlank());

        // Valid signature check
        assertTrue(RazorpaySandboxGateway.verifySignature(payload, signature, secret));

        // Invalid signature or secret
        assertFalse(RazorpaySandboxGateway.verifySignature(payload, "invalid_sig", secret));
        assertFalse(RazorpaySandboxGateway.verifySignature(payload, signature, "wrong_secret"));
        assertFalse(RazorpaySandboxGateway.verifySignature(null, signature, secret));
    }
}
