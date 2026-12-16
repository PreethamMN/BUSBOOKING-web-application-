package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.exception.ValidationException;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Passenger feedback and rating domain entity per PRD §6.14 and Rule 18.
 */
@Entity
@Table(name = "feedbacks", uniqueConstraints = {
        @UniqueConstraint(name = "uq_feedback_booking", columnNames = {"booking_id"})
})
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private Passenger passenger;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;

    @Column(nullable = false)
    private int rating;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Feedback() {}

    public Feedback(Booking booking, int rating, String comment) {
        this.booking = Objects.requireNonNull(booking, "Booking is required");
        this.passenger = Objects.requireNonNull(booking.getPassenger(), "Passenger is required");
        this.route = Objects.requireNonNull(booking.getTrip().getRoute(), "Route is required");
        this.bus = Objects.requireNonNull(booking.getTrip().getBus(), "Bus is required");

        if (rating < 1 || rating > 5) {
            throw new ValidationException("Rating must be between 1 and 5 stars");
        }
        this.rating = rating;
        this.comment = comment;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public Passenger getPassenger() {
        return passenger;
    }

    public Route getRoute() {
        return route;
    }

    public Bus getBus() {
        return bus;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Feedback that = (Feedback) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}