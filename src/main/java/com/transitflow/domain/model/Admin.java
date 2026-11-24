package com.transitflow.domain.model;

import com.transitflow.domain.enums.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Transport and Super Administrator entity.
 */
@Entity
@Table(name = "admins")
@PrimaryKeyJoinColumn(name = "user_id")
public class Admin extends User {

    protected Admin() {
        super();
    }

    public Admin(String fullName, String email, String passwordHash, Role role) {
        super(fullName, email, passwordHash, role);
        if (role != Role.SUPER_ADMIN && role != Role.TRANSPORT_ADMIN) {
            throw new IllegalArgumentException("Admin must have SUPER_ADMIN or TRANSPORT_ADMIN role");
        }
    }

    @Override
    public String dashboardPath() {
        return "/admin/dashboard";
    }
}
