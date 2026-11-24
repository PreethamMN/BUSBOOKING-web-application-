package com.transitflow.domain.model;

import com.transitflow.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Passenger user domain entity.
 */
@Entity
@Table(name = "passengers")
@PrimaryKeyJoinColumn(name = "user_id")
public class Passenger extends User {

    @Column(name = "passenger_code", nullable = false, unique = true, length = 30)
    private String passengerCode;

    @Column(length = 20)
    private String phone;

    protected Passenger() {
        super();
    }

    public Passenger(String fullName, String email, String passwordHash, String passengerCode, String phone) {
        super(fullName, email, passwordHash, Role.PASSENGER);
        this.passengerCode = passengerCode;
        this.phone = phone;
    }

    @Override
    public String dashboardPath() {
        return "/passenger/dashboard";
    }

    public void updatePhone(String phone) {
        this.phone = phone;
    }

    public String getPassengerCode() {
        return passengerCode;
    }

    public String getPhone() {
        return phone;
    }
}
