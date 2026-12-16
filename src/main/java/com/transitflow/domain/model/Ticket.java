package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Confirmed passenger ticket issued upon successful payment.
 */
@Entity
@Table(name = "tickets", uniqueConstraints = {
        @UniqueConstraint(name = "uq_ticket_booking", columnNames = {"booking_id"}),
        @UniqueConstraint(name = "uq_ticket_number", columnNames = {"ticket_number"})
})
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(name = "ticket_number", nullable = false, unique = true, length = 30)
    private String ticketNumber;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt = LocalDateTime.now();

    protected Ticket() {}

    public Ticket(Booking booking, String ticketNumber, LocalDateTime issuedAt) {
        this.booking = Objects.requireNonNull(booking, "Booking is required");
        this.ticketNumber = Objects.requireNonNull(ticketNumber, "Ticket number is required");
        this.issuedAt = issuedAt != null ? issuedAt : LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Ticket that = (Ticket) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}