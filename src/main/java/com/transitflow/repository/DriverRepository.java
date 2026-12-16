package com.transitflow.repository;

import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long> {
    Optional<Driver> findByEmail(String email);
    Optional<Driver> findByLicenceNumber(String licenceNumber);
    List<Driver> findByLicenceExpiryBefore(LocalDate date);
    List<Driver> findByLicenceExpiryBetween(LocalDate start, LocalDate end);
    List<Driver> findByAvailability(DriverAvailability availability);
    long countByAvailability(DriverAvailability availability);
    long countByLicenceExpiryBetween(LocalDate start, LocalDate end);
}
