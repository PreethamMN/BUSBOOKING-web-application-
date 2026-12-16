package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Time-based cancellation policy band definition per PRD §6.10.
 * Configures the percentage of fare refunded based on hours remaining before departure.
 */
@Entity
@Table(name = "cancellation_rules")
public class CancellationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "min_hours_before_departure", nullable = false)
    private int minHoursBeforeDeparture;

    @Column(name = "max_hours_before_departure")
    private Integer maxHoursBeforeDeparture;

    @Column(name = "refund_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal refundPercentage;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected CancellationRule() {}

    public CancellationRule(int minHoursBeforeDeparture, Integer maxHoursBeforeDeparture,
                            BigDecimal refundPercentage, String description) {
        this.minHoursBeforeDeparture = minHoursBeforeDeparture;
        this.maxHoursBeforeDeparture = maxHoursBeforeDeparture;
        this.refundPercentage = Objects.requireNonNull(refundPercentage, "Refund percentage is required");
        this.description = Objects.requireNonNull(description, "Description is required");
        this.active = true;
    }

    /**
     * Evaluates if this rule band matches the given lead hours before departure.
     * Lower bound is inclusive (>= minHours), upper bound is exclusive (< maxHours).
     */
    public boolean matches(double hours) {
        if (!active) {
            return false;
        }
        if (hours < minHoursBeforeDeparture) {
            return false;
        }
        if (maxHoursBeforeDeparture != null && hours >= maxHoursBeforeDeparture) {
            return false;
        }
        return true;
    }

    public void update(BigDecimal refundPercentage, String description, boolean active) {
        this.refundPercentage = Objects.requireNonNull(refundPercentage, "Refund percentage is required");
        this.description = Objects.requireNonNull(description, "Description is required");
        this.active = active;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public int getMinHoursBeforeDeparture() {
        return minHoursBeforeDeparture;
    }

    public Integer getMaxHoursBeforeDeparture() {
        return maxHoursBeforeDeparture;
    }

    public BigDecimal getRefundPercentage() {
        return refundPercentage;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        CancellationRule that = (CancellationRule) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}