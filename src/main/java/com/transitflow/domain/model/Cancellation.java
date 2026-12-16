package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.util.Money;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Record of a booking cancellation per PRD §6.10.
 * Enforces one-to-one cancellation per booking (booking_id is unique).
 */
@Entity
@Table(name = "cancellations", uniqueConstraints = {
        @UniqueConstraint(name = "uq_cancellation_booking", columnNames = {"booking_id"})
})
public class Cancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "refund_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "charge_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal chargeAmount;

    @Column(name = "cancelled_at", nullable = false)
    private LocalDateTime cancelledAt = LocalDateTime.now();

    protected Cancellation() {}

    public Cancellation(Booking booking, User actor, String reason,
                        BigDecimal totalAmount, BigDecimal refundAmount, BigDecimal chargeAmount,
                        LocalDateTime cancelledAt) {
        this.booking = Objects.requireNonNull(booking, "Booking is required");
        this.actor = Objects.requireNonNull(actor, "Actor is required");
        this.reason = Objects.requireNonNull(reason, "Reason is required");
        this.totalAmount = Money.of(totalAmount);
        this.refundAmount = Money.of(refundAmount);
        this.chargeAmount = Money.of(chargeAmount);
        this.cancelledAt = cancelledAt != null ? cancelledAt : LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public User getActor() {
        return actor;
    }

    public String getReason() {
        return reason;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public BigDecimal getChargeAmount() {
        return chargeAmount;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Cancellation that = (Cancellation) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}