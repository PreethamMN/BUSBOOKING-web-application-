package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.exception.InvalidTripStatusTransitionException;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Trip instance entity representing a scheduled journey on a specific date.
 */
@Entity
@Table(name = "trips")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id")
    private Schedule schedule;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @Column(name = "trip_date", nullable = false)
    private LocalDate tripDate;

    @Column(name = "departure_at", nullable = false)
    private LocalDateTime departureAt;

    @Column(name = "arrival_at", nullable = false)
    private LocalDateTime arrivalAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TripStatus status = TripStatus.SCHEDULED;

    @Column(name = "delay_notified", nullable = false)
    private boolean delayNotified = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Trip() {}

    public Trip(Schedule schedule, Route route, Bus bus, Driver driver,
                LocalDate tripDate, LocalDateTime departureAt, LocalDateTime arrivalAt) {
        this.schedule = schedule;
        this.route = Objects.requireNonNull(route, "Route is required");
        this.bus = Objects.requireNonNull(bus, "Bus is required");
        this.driver = Objects.requireNonNull(driver, "Driver is required");
        this.tripDate = Objects.requireNonNull(tripDate, "Trip date is required");
        this.departureAt = Objects.requireNonNull(departureAt, "Departure time is required");
        this.arrivalAt = Objects.requireNonNull(arrivalAt, "Arrival time is required");
        this.status = TripStatus.SCHEDULED;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Advances trip lifecycle status enforcing valid state transitions.
     *
     * @param next target TripStatus
     * @throws InvalidTripStatusTransitionException if transition is not permitted
     */
    public void changeStatus(TripStatus next) {
        if (!this.status.canTransitionTo(next)) {
            throw new InvalidTripStatusTransitionException(this.status, next);
        }
        this.status = next;
    }

    public void reassignBus(Bus newBus) {
        this.bus = Objects.requireNonNull(newBus, "Bus is required");
    }

    public void reassignDriver(Driver newDriver) {
        this.driver = Objects.requireNonNull(newDriver, "Driver is required");
    }

    public boolean isCancelled() {
        return this.status == TripStatus.CANCELLED;
    }

    public boolean isCompleted() {
        return this.status == TripStatus.COMPLETED;
    }

    public boolean isDeparted() {
        return this.status == TripStatus.DEPARTED;
    }

    public boolean isDelayNotified() {
        return delayNotified;
    }

    public void setDelayNotified(boolean delayNotified) {
        this.delayNotified = delayNotified;
    }

    public Long getId() {
        return id;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    public Route getRoute() {
        return route;
    }

    public Bus getBus() {
        return bus;
    }

    public Driver getDriver() {
        return driver;
    }

    public LocalDate getTripDate() {
        return tripDate;
    }

    public LocalDateTime getDepartureAt() {
        return departureAt;
    }

    public LocalDateTime getArrivalAt() {
        return arrivalAt;
    }

    public TripStatus getStatus() {
        return status;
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
        Trip that = (Trip) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}