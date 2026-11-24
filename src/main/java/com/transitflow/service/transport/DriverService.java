package com.transitflow.service.transport;

import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.model.Driver;
import com.transitflow.dto.DriverUpdateForm;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.DriverRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service managing Driver records, availability, and licence compliance per PRD §6.5.
 */
@Service
@Transactional
public class DriverService {

    private static final Logger log = LoggerFactory.getLogger(DriverService.class);

    private final DriverRepository driverRepository;
    private final Clock clock;
    private final AuditService auditService;

    public DriverService(DriverRepository driverRepository, Clock clock, AuditService auditService) {
        this.driverRepository = driverRepository;
        this.clock = clock;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Driver> listAllDrivers() {
        return driverRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Driver> findById(Long id) {
        return driverRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Driver getRequiredDriver(Long id) {
        return driverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with ID: " + id));
    }

    public Driver updateAvailability(Long id, DriverAvailability availability, Long actorUserId) {
        Driver driver = getRequiredDriver(id);
        DriverAvailability previous = driver.getAvailability();
        driver.updateAvailability(availability);
        Driver saved = driverRepository.save(driver);

        auditService.record(actorUserId, "UPDATE", "Driver", driver.getId(),
                "Changed availability of " + driver.getFullName() + " from " + previous + " to " + availability);
        log.info("Driver {} availability updated from {} to {}", driver.getId(), previous, availability);
        return saved;
    }

    public Driver updateDriver(Long id, DriverUpdateForm form, Long actorUserId) {
        Driver driver = getRequiredDriver(id);
        driver.updatePhone(form.phone());
        driver.updateLicence(form.licenceNumber(), form.licenceExpiry());
        driver.updateAvailability(form.availability());
        Driver saved = driverRepository.save(driver);

        auditService.record(actorUserId, "UPDATE", "Driver", driver.getId(),
                "Updated details for driver " + driver.getFullName());
        log.info("Driver {} details updated by actor {}", driver.getId(), actorUserId);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Driver> listExpiringLicences(int withinDays) {
        LocalDate today = LocalDate.now(clock);
        LocalDate threshold = today.plusDays(withinDays);
        return driverRepository.findByLicenceExpiryBetween(today, threshold);
    }
}
