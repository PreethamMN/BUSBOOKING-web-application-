package com.transitflow.domain.model;

import java.util.Objects;
import org.hibernate.Hibernate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Bus stop component within an aggregated Route.
 */
@Entity
@Table(name = "bus_stops")
public class BusStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @Column(name = "stop_name", nullable = false, length = 100)
    private String stopName;

    @Column(name = "stop_order", nullable = false)
    private int stopOrder;

    @Column(name = "distance_from_source_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanceFromSourceKm;

    @Column(name = "minutes_from_departure", nullable = false)
    private int minutesFromDeparture;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    protected BusStop() {
    }

    public BusStop(String stopName, int stopOrder, BigDecimal distanceFromSourceKm, int minutesFromDeparture, Double latitude, Double longitude) {
        this.stopName = stopName;
        this.stopOrder = stopOrder;
        this.distanceFromSourceKm = distanceFromSourceKm != null ? distanceFromSourceKm.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.minutesFromDeparture = minutesFromDeparture;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void setRoute(Route route) {
        this.route = route;
    }

    public Long getId() {
        return id;
    }

    public Route getRoute() {
        return route;
    }

    public String getStopName() {
        return stopName;
    }

    public int getStopOrder() {
        return stopOrder;
    }

    public BigDecimal getDistanceFromSourceKm() {
        return distanceFromSourceKm;
    }

    public int getMinutesFromDeparture() {
        return minutesFromDeparture;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        BusStop that = (BusStop) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}