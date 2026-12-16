package com.transitflow.domain.model;

import java.util.Objects;
import org.hibernate.Hibernate;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.BusStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Bus domain entity demonstrating Encapsulation.
 * Operational status transitions are guarded through explicit methods.
 */
@Entity
@Table(name = "buses")
public class Bus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "registration_number", nullable = false, unique = true, length = 30)
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BusCategory category;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "seats_per_row", nullable = false)
    private int seatsPerRow = 4;

    @Column(length = 255)
    private String amenities;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BusStatus status = BusStatus.OPERATIONAL;

    @OneToMany(mappedBy = "bus", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @OrderBy("startDate DESC")
    private List<BusMaintenance> maintenanceHistory = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected Bus() {
    }

    public Bus(String registrationNumber, BusCategory category, int capacity, int seatsPerRow, String amenities) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Bus capacity must be greater than zero");
        }
        if (seatsPerRow <= 0) {
            throw new IllegalArgumentException("Seats per row must be greater than zero");
        }
        this.registrationNumber = registrationNumber;
        this.category = category;
        this.capacity = capacity;
        this.seatsPerRow = seatsPerRow;
        this.amenities = amenities;
        this.status = BusStatus.OPERATIONAL;
    }

    public void markUnderMaintenance() {
        this.status = BusStatus.UNDER_MAINTENANCE;
        this.updatedAt = LocalDateTime.now();
    }

    public void markOperational() {
        this.status = BusStatus.OPERATIONAL;
        this.updatedAt = LocalDateTime.now();
    }

    public void deactivate() {
        this.status = BusStatus.INACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isOperational() {
        return this.status == BusStatus.OPERATIONAL;
    }

    public void updateDetails(BusCategory category, int capacity, int seatsPerRow, String amenities) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Bus capacity must be greater than zero");
        }
        if (seatsPerRow <= 0) {
            throw new IllegalArgumentException("Seats per row must be greater than zero");
        }
        this.category = category;
        this.capacity = capacity;
        this.seatsPerRow = seatsPerRow;
        this.amenities = amenities;
        this.updatedAt = LocalDateTime.now();
    }

    public void addMaintenanceRecord(BusMaintenance record) {
        this.maintenanceHistory.add(record);
        markUnderMaintenance();
    }

    public Long getId() {
        return id;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public BusCategory getCategory() {
        return category;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getSeatsPerRow() {
        return seatsPerRow;
    }

    public String getAmenities() {
        return amenities;
    }

    public BusStatus getStatus() {
        return status;
    }

    public List<BusMaintenance> getMaintenanceHistory() {
        return maintenanceHistory;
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
        Bus that = (Bus) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}