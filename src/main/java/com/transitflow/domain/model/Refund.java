package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.domain.enums.RefundStatus;
import com.transitflow.util.Money;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Refund transaction record initiated upon booking cancellation per PRD §6.10.
 */
@Entity
@Table(name = "refunds")
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cancellation_id", nullable = false)
    private Cancellation cancellation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RefundStatus status = RefundStatus.PENDING;

    @Column(name = "gateway_reference", length = 100)
    private String gatewayReference;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Refund() {}

    public Refund(Cancellation cancellation, Booking booking, BigDecimal amount, RefundStatus status, LocalDateTime createdAt) {
        this.cancellation = Objects.requireNonNull(cancellation, "Cancellation is required");
        this.booking = Objects.requireNonNull(booking, "Booking is required");
        this.amount = Money.of(amount);
        this.status = status != null ? status : RefundStatus.PENDING;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public void markProcessed(String gatewayReference, LocalDateTime processedAt) {
        this.status = RefundStatus.PROCESSED;
        this.gatewayReference = gatewayReference;
        this.processedAt = processedAt != null ? processedAt : LocalDateTime.now();
    }

    public void markFailed() {
        this.status = RefundStatus.FAILED;
    }

    public Long getId() {
        return id;
    }

    public Cancellation getCancellation() {
        return cancellation;
    }

    public Booking getBooking() {
        return booking;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public RefundStatus getStatus() {
        return status;
    }

    public String getGatewayReference() {
        return gatewayReference;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Refund that = (Refund) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}