package com.transitflow.domain.model;

import org.hibernate.Hibernate;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Historical resolution response to a customer grievance per PRD §6.14.
 */
@Entity
@Table(name = "complaint_responses", indexes = {
        @Index(name = "idx_complaint_response", columnList = "complaint_id")
})
public class ComplaintResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "responder_id", nullable = false)
    private User responder;

    @Column(name = "responder_role", nullable = false, length = 50)
    private String responderRole;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected ComplaintResponse() {}

    public ComplaintResponse(Complaint complaint, User responder, String responderRole, String message) {
        this.complaint = Objects.requireNonNull(complaint, "Complaint is required");
        this.responder = Objects.requireNonNull(responder, "Responder user is required");
        this.responderRole = Objects.requireNonNull(responderRole, "Responder role is required");
        this.message = Objects.requireNonNull(message, "Response message is required");
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Complaint getComplaint() {
        return complaint;
    }

    public User getResponder() {
        return responder;
    }

    public String getResponderRole() {
        return responderRole;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        ComplaintResponse that = (ComplaintResponse) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}