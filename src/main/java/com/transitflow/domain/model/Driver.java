package com.transitflow.domain.model;

import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Driver user domain entity.
 */
@Entity
@Table(name = "drivers")
@PrimaryKeyJoinColumn(name = "user_id")
public class Driver extends User {

    @Column(length = 20)
    private String phone;

    @Column(name = "licence_number", nullable = false, unique = true, length = 50)
    private String licenceNumber;

    @Column(name = "licence_expiry", nullable = false)
    private LocalDate licenceExpiry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DriverAvailability availability = DriverAvailability.AVAILABLE;

    protected Driver() {
        super();
    }

    public Driver(String fullName, String email, String passwordHash, String phone, String licenceNumber, LocalDate licenceExpiry) {
        super(fullName, email, passwordHash, Role.DRIVER);
        this.phone = phone;
        this.licenceNumber = licenceNumber;
        this.licenceExpiry = licenceExpiry;
        this.availability = DriverAvailability.AVAILABLE;
    }

    @Override
    public String dashboardPath() {
        return "/driver/dashboard";
    }

    public void updateAvailability(DriverAvailability availability) {
        this.availability = availability;
    }

    public void updateLicence(String licenceNumber, LocalDate licenceExpiry) {
        this.licenceNumber = licenceNumber;
        this.licenceExpiry = licenceExpiry;
    }

    public void updatePhone(String phone) {
        this.phone = phone;
    }

    public boolean isLicenceValid(LocalDate onDate) {
        return licenceExpiry != null && !licenceExpiry.isBefore(onDate);
    }

    public String getPhone() {
        return phone;
    }

    public String getLicenceNumber() {
        return licenceNumber;
    }

    public LocalDate getLicenceExpiry() {
        return licenceExpiry;
    }

    public DriverAvailability getAvailability() {
        return availability;
    }
}
