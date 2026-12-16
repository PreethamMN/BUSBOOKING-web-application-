package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.util.Money;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Configurable fare calculation rule per BusCategory per PRD §6.9.
 */
@Entity
@Table(name = "fare_rules")
public class FareRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "bus_category", nullable = false, unique = true, length = 30)
    private BusCategory busCategory;

    @Column(name = "base_rate_per_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal baseRatePerKm;

    @Column(name = "category_multiplier", nullable = false, precision = 5, scale = 2)
    private BigDecimal categoryMultiplier;

    @Column(name = "reservation_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal reservationFee;

    @Column(name = "minimum_fare", nullable = false, precision = 10, scale = 2)
    private BigDecimal minimumFare;

    @Column(name = "flat_fare_distance_threshold_km", nullable = false, precision = 5, scale = 2)
    private BigDecimal flatFareDistanceThresholdKm = Money.of("10.00");

    @Column(name = "flat_fare_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal flatFareRate = Money.of("25.00");

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected FareRule() {}

    public FareRule(BusCategory busCategory, BigDecimal baseRatePerKm, BigDecimal categoryMultiplier,
                    BigDecimal reservationFee, BigDecimal minimumFare) {
        this.busCategory = Objects.requireNonNull(busCategory, "Bus category is required");
        this.baseRatePerKm = Money.of(baseRatePerKm);
        this.categoryMultiplier = Money.of(categoryMultiplier);
        this.reservationFee = Money.of(reservationFee);
        this.minimumFare = Money.of(minimumFare);
        this.flatFareDistanceThresholdKm = Money.of("10.00");
        this.flatFareRate = Money.of("25.00");
        this.active = true;
        this.updatedAt = LocalDateTime.now();
    }

    public void update(BigDecimal baseRatePerKm, BigDecimal categoryMultiplier,
                       BigDecimal reservationFee, BigDecimal minimumFare,
                       BigDecimal flatFareDistanceThresholdKm, BigDecimal flatFareRate,
                       boolean active) {
        this.baseRatePerKm = Money.of(baseRatePerKm);
        this.categoryMultiplier = Money.of(categoryMultiplier);
        this.reservationFee = Money.of(reservationFee);
        this.minimumFare = Money.of(minimumFare);
        if (flatFareDistanceThresholdKm != null) {
            this.flatFareDistanceThresholdKm = Money.of(flatFareDistanceThresholdKm);
        }
        if (flatFareRate != null) {
            this.flatFareRate = Money.of(flatFareRate);
        }
        this.active = active;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public BusCategory getBusCategory() {
        return busCategory;
    }

    public BigDecimal getBaseRatePerKm() {
        return baseRatePerKm;
    }

    public BigDecimal getCategoryMultiplier() {
        return categoryMultiplier;
    }

    public BigDecimal getReservationFee() {
        return reservationFee;
    }

    public BigDecimal getMinimumFare() {
        return minimumFare;
    }

    public BigDecimal getFlatFareDistanceThresholdKm() {
        return flatFareDistanceThresholdKm;
    }

    public BigDecimal getFlatFareRate() {
        return flatFareRate;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        FareRule that = (FareRule) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}