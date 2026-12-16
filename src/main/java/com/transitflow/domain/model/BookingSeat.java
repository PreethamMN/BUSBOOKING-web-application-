package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.util.Money;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Line item recording individual seat reservation and fare snapshot within a Booking.
 */
@Entity
@Table(name = "booking_seats")
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_seat_id", nullable = false)
    private TripSeat tripSeat;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fare;

    protected BookingSeat() {}

    public BookingSeat(Booking booking, TripSeat tripSeat, String seatNumber, BigDecimal fare) {
        this.booking = Objects.requireNonNull(booking, "Booking is required");
        this.tripSeat = Objects.requireNonNull(tripSeat, "TripSeat is required");
        this.seatNumber = Objects.requireNonNull(seatNumber, "Seat number is required");
        this.fare = Money.of(fare);
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public TripSeat getTripSeat() {
        return tripSeat;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public BigDecimal getFare() {
        return fare;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        BookingSeat that = (BookingSeat) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}