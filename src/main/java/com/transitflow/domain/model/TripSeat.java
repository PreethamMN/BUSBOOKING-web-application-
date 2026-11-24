package com.transitflow.domain.model;

import com.transitflow.domain.enums.SeatStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * TripSeat entity representing individual seat availability on a specific Trip.
 * Uses optimistic locking (@Version) and DB unique constraint (trip_id, seat_number) to prevent double-booking.
 */
@Entity
@Table(name = "trip_seats", uniqueConstraints = {
        @UniqueConstraint(name = "uq_trip_seat", columnNames = {"trip_id", "seat_number"})
})
public class TripSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(name = "held_until")
    private LocalDateTime heldUntil;

    @Column(name = "booking_id")
    private Long bookingId;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected TripSeat() {}

    public TripSeat(Trip trip, String seatNumber) {
        this.trip = Objects.requireNonNull(trip, "Trip is required");
        this.seatNumber = Objects.requireNonNull(seatNumber, "Seat number is required");
        this.status = SeatStatus.AVAILABLE;
    }

    /**
     * Checks if this seat can be held or booked as of the given timestamp.
     * An expired hold is considered available.
     */
    public boolean isAvailableAt(LocalDateTime now) {
        if (status == SeatStatus.AVAILABLE) {
            return true;
        }
        if (status == SeatStatus.HELD && heldUntil != null && heldUntil.isBefore(now)) {
            return true;
        }
        return false;
    }

    /**
     * Places a hold on this seat for a pending booking until the specified expiry time.
     */
    public void hold(Long bookingId, LocalDateTime until) {
        this.status = SeatStatus.HELD;
        this.bookingId = bookingId;
        this.heldUntil = until;
    }

    /**
     * Confirms booking on this seat.
     */
    public void book() {
        this.status = SeatStatus.BOOKED;
        this.heldUntil = null;
    }

    /**
     * Releases any existing hold or booking, resetting the seat to AVAILABLE.
     */
    public void release() {
        this.status = SeatStatus.AVAILABLE;
        this.heldUntil = null;
        this.bookingId = null;
    }

    public Long getId() {
        return id;
    }

    public Trip getTrip() {
        return trip;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public LocalDateTime getHeldUntil() {
        return heldUntil;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public Long getVersion() {
        return version;
    }
}
