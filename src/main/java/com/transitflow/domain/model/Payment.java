package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.domain.enums.PaymentMethod;
import com.transitflow.domain.enums.PaymentStatus;
import com.transitflow.util.Money;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Payment transaction record capturing gateway confirmation, method, status, and idempotency key.
 */
@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payments_idempotency", columnList = "idempotency_key")
})
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(name = "gateway_reference", length = 100)
    private String gatewayReference;

    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Payment() {}

    public Payment(Booking booking, BigDecimal amount, PaymentMethod method, PaymentStatus status,
                   String gatewayReference, String idempotencyKey, LocalDateTime paidAt) {
        this.booking = Objects.requireNonNull(booking, "Booking is required");
        this.amount = Money.of(amount);
        this.method = Objects.requireNonNull(method, "Payment method is required");
        this.status = Objects.requireNonNull(status, "Payment status is required");
        this.gatewayReference = gatewayReference;
        this.idempotencyKey = idempotencyKey;
        this.paidAt = paidAt;
        this.createdAt = LocalDateTime.now();
    }

    public void markRefunded() {
        this.status = PaymentStatus.REFUNDED;
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getGatewayReference() {
        return gatewayReference;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Payment that = (Payment) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}