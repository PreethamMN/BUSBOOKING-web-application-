package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.domain.converter.DayOfWeekSetConverter;
import jakarta.persistence.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Schedule recurring master entity defining regular bus runs.
 */
@Entity
@Table(name = "schedules")
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "default_bus_id", nullable = false)
    private Bus defaultBus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "default_driver_id", nullable = false)
    private Driver defaultDriver;

    @Column(name = "departure_time", nullable = false)
    private LocalTime departureTime;

    @Convert(converter = DayOfWeekSetConverter.class)
    @Column(name = "days_of_week", nullable = false)
    private Set<DayOfWeek> daysOfWeek = EnumSet.noneOf(DayOfWeek.class);

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to", nullable = false)
    private LocalDate validTo;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Schedule() {}

    public Schedule(Route route, Bus defaultBus, Driver defaultDriver,
                    LocalTime departureTime, Set<DayOfWeek> daysOfWeek,
                    LocalDate validFrom, LocalDate validTo) {
        this.route = Objects.requireNonNull(route, "Route is required");
        this.defaultBus = Objects.requireNonNull(defaultBus, "Default bus is required");
        this.defaultDriver = Objects.requireNonNull(defaultDriver, "Default driver is required");
        this.departureTime = Objects.requireNonNull(departureTime, "Departure time is required");
        this.daysOfWeek = daysOfWeek != null ? EnumSet.copyOf(daysOfWeek) : EnumSet.noneOf(DayOfWeek.class);
        this.validFrom = Objects.requireNonNull(validFrom, "Valid from date is required");
        this.validTo = Objects.requireNonNull(validTo, "Valid to date is required");
        this.active = true;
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

    public boolean runsOn(DayOfWeek dayOfWeek) {
        return daysOfWeek != null && daysOfWeek.contains(dayOfWeek);
    }

    public boolean isValidOn(LocalDate date) {
        return active && date != null && !date.isBefore(validFrom) && !date.isAfter(validTo);
    }

    public void update(Route route, Bus defaultBus, Driver defaultDriver,
                       LocalTime departureTime, Set<DayOfWeek> daysOfWeek,
                       LocalDate validFrom, LocalDate validTo) {
        this.route = Objects.requireNonNull(route, "Route is required");
        this.defaultBus = Objects.requireNonNull(defaultBus, "Default bus is required");
        this.defaultDriver = Objects.requireNonNull(defaultDriver, "Default driver is required");
        this.departureTime = Objects.requireNonNull(departureTime, "Departure time is required");
        this.daysOfWeek = daysOfWeek != null ? EnumSet.copyOf(daysOfWeek) : EnumSet.noneOf(DayOfWeek.class);
        this.validFrom = Objects.requireNonNull(validFrom, "Valid from date is required");
        this.validTo = Objects.requireNonNull(validTo, "Valid to date is required");
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public Route getRoute() {
        return route;
    }

    public Bus getDefaultBus() {
        return defaultBus;
    }

    public Driver getDefaultDriver() {
        return defaultDriver;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public Set<DayOfWeek> getDaysOfWeek() {
        return Collections.unmodifiableSet(daysOfWeek);
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public LocalDate getValidTo() {
        return validTo;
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
        Schedule that = (Schedule) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}