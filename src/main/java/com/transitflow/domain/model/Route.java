package com.transitflow.domain.model;

import java.util.Objects;
import org.hibernate.Hibernate;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Route entity aggregating ordered bus stops.
 * Demonstrates OOP Aggregation and Java 21 Sequenced Collections (getFirst() / getLast()).
 */
@Entity
@Table(name = "routes")
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String source;

    @Column(nullable = false, length = 100)
    private String destination;

    @Column(name = "distance_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "est_duration_minutes", nullable = false)
    private int estDurationMinutes;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @OrderBy("stopOrder ASC")
    private List<BusStop> stops = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected Route() {
    }

    public Route(String code, String source, String destination, BigDecimal distanceKm, int estDurationMinutes) {
        this.code = code;
        this.source = source;
        this.destination = destination;
        this.distanceKm = distanceKm != null ? distanceKm.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.estDurationMinutes = estDurationMinutes;
        this.active = true;
    }

    public void addStop(BusStop stop) {
        stop.setRoute(this);
        this.stops.add(stop);
        this.updatedAt = LocalDateTime.now();
    }

    public void clearStops() {
        this.stops.clear();
        this.updatedAt = LocalDateTime.now();
    }

    public void updateDetails(String source, String destination, BigDecimal distanceKm, int estDurationMinutes) {
        this.source = source;
        this.destination = destination;
        this.distanceKm = distanceKm != null ? distanceKm.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.estDurationMinutes = estDurationMinutes;
        this.updatedAt = LocalDateTime.now();
    }

    public void deactivate() {
        this.active = false;
        this.updatedAt = LocalDateTime.now();
    }

    public void activate() {
        this.active = true;
        this.updatedAt = LocalDateTime.now();
    }

    public BusStop getFirstStop() {
        return stops.isEmpty() ? null : stops.getFirst();
    }

    public BusStop getLastStop() {
        return stops.isEmpty() ? null : stops.getLast();
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public int getEstDurationMinutes() {
        return estDurationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public List<BusStop> getStops() {
        return stops;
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
        Route that = (Route) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}