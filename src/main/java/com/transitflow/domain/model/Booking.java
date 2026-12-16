package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.util.Money;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Passenger ticket reservation aggregate root per PRD §10 and §11.
 */
@Entity
@Table(name = "bookings", uniqueConstraints = {
        @UniqueConstraint(name = "uq_booking_reference", columnNames = {"reference"})
})
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private Passenger passenger;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BookingStatus status = BookingStatus.PENDING_PAYMENT;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "hold_expires_at")
    private LocalDateTime holdExpiresAt;

    @Column(name = "reminder_sent", nullable = false)
    private boolean reminderSent = false;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<BookingSeat> bookingSeats = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected Booking() {}

    public Booking(String reference, Passenger passenger, Trip trip, BigDecimal totalAmount, LocalDateTime holdExpiresAt) {
        this.reference = Objects.requireNonNull(reference, "Booking reference is required");
        this.passenger = Objects.requireNonNull(passenger, "Passenger is required");
        this.trip = Objects.requireNonNull(trip, "Trip is required");
        this.totalAmount = Money.of(totalAmount);
        this.holdExpiresAt = holdExpiresAt;
        this.status = BookingStatus.PENDING_PAYMENT;
    }

    public void addSeat(BookingSeat seat) {
        this.bookingSeats.add(seat);
    }

    public boolean isHoldExpired(LocalDateTime now) {
        return this.status == BookingStatus.PENDING_PAYMENT && holdExpiresAt != null && holdExpiresAt.isBefore(now);
    }

    public void confirm() {
        this.status = BookingStatus.CONFIRMED;
        this.holdExpiresAt = null;
        this.updatedAt = LocalDateTime.now();
    }

    public void expire() {
        this.status = BookingStatus.EXPIRED;
        this.updatedAt = LocalDateTime.now();
    }

    public void cancel() {
        this.status = BookingStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isConfirmed() {
        return this.status == BookingStatus.CONFIRMED;
    }

    public boolean isPendingPayment() {
        return this.status == BookingStatus.PENDING_PAYMENT;
    }

    public boolean isReminderSent() {
        return reminderSent;
    }

    public void markReminderSent() {
        this.reminderSent = true;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public Passenger getPassenger() {
        return passenger;
    }

    public Trip getTrip() {
        return trip;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public LocalDateTime getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public List<BookingSeat> getBookingSeats() {
        return Collections.unmodifiableList(bookingSeats);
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
        Booking that = (Booking) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}