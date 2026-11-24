package com.transitflow.config;

import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Admin;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Passenger;
import com.transitflow.repository.AdminRepository;
import com.transitflow.repository.DriverRepository;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Dev-profile seed data runner.
 * Populates standard assessment and test user accounts with BCrypt-hashed passwords.
 */
@Component
@Profile({"dev", "default"})
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final PassengerRepository passengerRepository;
    private final DriverRepository driverRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(UserRepository userRepository,
                         PassengerRepository passengerRepository,
                         DriverRepository driverRepository,
                         AdminRepository adminRepository,
                         PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passengerRepository = passengerRepository;
        this.driverRepository = driverRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail("super@transitflow.dev")) {
            Admin superAdmin = new Admin(
                    "Super Administrator",
                    "super@transitflow.dev",
                    passwordEncoder.encode("Admin@123"),
                    Role.SUPER_ADMIN
            );
            adminRepository.save(superAdmin);
            log.info("Seeded SUPER_ADMIN: super@transitflow.dev");
        }

        if (!userRepository.existsByEmail("admin@transitflow.dev")) {
            Admin transportAdmin = new Admin(
                    "Transport Administrator",
                    "admin@transitflow.dev",
                    passwordEncoder.encode("Admin@123"),
                    Role.TRANSPORT_ADMIN
            );
            adminRepository.save(transportAdmin);
            log.info("Seeded TRANSPORT_ADMIN: admin@transitflow.dev");
        }

        if (!userRepository.existsByEmail("driver1@transitflow.dev")) {
            Driver driver = new Driver(
                    "Ramesh Kumar",
                    "driver1@transitflow.dev",
                    passwordEncoder.encode("Driver@123"),
                    "9876543210",
                    "DL-01-2024-9999",
                    LocalDate.now().plusYears(3)
            );
            driverRepository.save(driver);
            log.info("Seeded DRIVER: driver1@transitflow.dev");
        }

        if (!userRepository.existsByEmail("passenger1@transitflow.dev")) {
            Passenger passenger = new Passenger(
                    "Anita Sharma",
                    "passenger1@transitflow.dev",
                    passwordEncoder.encode("Pass@123"),
                    "PSG-000001",
                    "9876500001"
            );
            passengerRepository.save(passenger);
            log.info("Seeded PASSENGER: passenger1@transitflow.dev");
        }
    }
}
