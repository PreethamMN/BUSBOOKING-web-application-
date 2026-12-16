package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import com.transitflow.domain.enums.ComplaintCategory;
import com.transitflow.domain.enums.ComplaintStatus;
import com.transitflow.exception.InvalidComplaintStatusTransitionException;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Passenger service complaint entity per PRD §6.14.
 */
@Entity
@Table(name = "complaints", indexes = {
        @Index(name = "idx_complaint_passenger", columnList = "passenger_id"),
        @Index(name = "idx_complaint_status", columnList = "status")
})
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private Passenger passenger;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ComplaintCategory category;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt ASC")
    private List<ComplaintResponse> responses = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected Complaint() {}

    public Complaint(Passenger passenger, Booking booking, ComplaintCategory category, String title, String description) {
        this.passenger = Objects.requireNonNull(passenger, "Passenger is required");
        this.booking = booking;
        this.category = Objects.requireNonNull(category, "Complaint category is required");
        this.title = Objects.requireNonNull(title, "Title is required");
        this.description = Objects.requireNonNull(description, "Description is required");
        this.status = ComplaintStatus.OPEN;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void changeStatus(ComplaintStatus next) {
        Objects.requireNonNull(next, "Target status cannot be null");
        if (!this.status.canTransitionTo(next)) {
            throw new InvalidComplaintStatusTransitionException(this.status, next);
        }
        this.status = next;
        this.updatedAt = LocalDateTime.now();
    }

    public void addResponse(ComplaintResponse response) {
        this.responses.add(response);
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Passenger getPassenger() {
        return passenger;
    }

    public Booking getBooking() {
        return booking;
    }

    public ComplaintCategory getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public List<ComplaintResponse> getResponses() {
        return Collections.unmodifiableList(responses);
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
        Complaint that = (Complaint) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}