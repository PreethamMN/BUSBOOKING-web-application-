package com.transitflow.service.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Optional Razorpay Sandbox Gateway integration per PRD §6.10 &amp; §8.3.
 * Activated conditionally via property {@code transitflow.payment.gateway=razorpay}.
 * Provides payment execution adapter and HMAC-SHA256 cryptographic webhook signature verification.
 */
@Component
@ConditionalOnProperty(name = "transitflow.payment.gateway", havingValue = "razorpay")
public class RazorpaySandboxGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(RazorpaySandboxGateway.class);
    private static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";

    private final String keyId;
    private final String keySecret;

    public RazorpaySandboxGateway(
            @Value("${transitflow.payment.razorpay.key-id:rzp_test_mockKeyId}") String keyId,
            @Value("${transitflow.payment.razorpay.key-secret:mockSecretKey123}") String keySecret
    ) {
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    @Override
    public PaymentResult charge(PaymentRequest request) {
        log.info("Processing Razorpay Sandbox charge for order {} (Key ID: {}, amount: ₹{})",
                request.reference(), keyId, request.amount());

        String outcome = request.simulateOutcome() != null ? request.simulateOutcome().toUpperCase() : "SUCCESS";

        return switch (outcome) {
            case "FAIL" -> new PaymentResult.PaymentFailure("Razorpay sandbox payment failed or rejected by customer");
            case "PENDING" -> new PaymentResult.PaymentPending("order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14));
            default -> new PaymentResult.PaymentSuccess("pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14), request.amount());
        };
    }

    /**
     * Verifies HMAC-SHA256 signature for Razorpay webhooks and payment callbacks per Razorpay API standards.
     *
     * @param payload   Data payload (e.g. order_id + "|" + payment_id)
     * @param signature Expected hex signature
     * @param secret    Webhook / API secret
     * @return true if signature is valid and authentic, false otherwise
     */
    public static boolean verifySignature(String payload, String signature, String secret) {
        if (payload == null || signature == null || secret == null) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256_ALGORITHM);
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256_ALGORITHM);
            mac.init(secretKey);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String calculatedHex = HexFormat.of().formatHex(hash);
            return calculatedHex.equalsIgnoreCase(signature.trim());
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("Error computing HMAC-SHA256 signature verification", e);
            return false;
        }
    }

    /**
     * Helper to compute HMAC-SHA256 signature for tests or webhook generation.
     */
    public static String computeSignature(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256_ALGORITHM);
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256_ALGORITHM);
            mac.init(secretKey);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256", e);
        }
    }

    public String getKeyId() {
        return keyId;
    }
}
