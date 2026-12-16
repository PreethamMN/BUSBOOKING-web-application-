package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Persisted telemetry point recorded for active bus trips per PRD §6.11 and §10.
 */
@Entity
@Table(name = "bus_locations", indexes = {
        @Index(name = "idx_bus_locations_trip_time", columnList = "trip_id, recorded_at DESC")
})
public class BusLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Column(name = "speed_kmh")
    private Double speedKmh;

    @Column(name = "last_stop_order")
    private Integer lastStopOrder;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    protected BusLocation() {}

    public BusLocation(Trip trip, double latitude, double longitude, Double speedKmh, Integer lastStopOrder, LocalDateTime recordedAt) {
        this.trip = Objects.requireNonNull(trip, "Trip cannot be null");
        this.latitude = latitude;
        this.longitude = longitude;
        this.speedKmh = speedKmh;
        this.lastStopOrder = lastStopOrder;
        this.recordedAt = Objects.requireNonNull(recordedAt, "RecordedAt timestamp cannot be null");
    }

    public Long getId() {
        return id;
    }

    public Trip getTrip() {
        return trip;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public Double getSpeedKmh() {
        return speedKmh;
    }

    public Integer getLastStopOrder() {
        return lastStopOrder;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        BusLocation that = (BusLocation) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}