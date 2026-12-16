package com.transitflow.service.transport;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.BusStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.BusMaintenance;
import com.transitflow.dto.BusForm;
import com.transitflow.dto.BusMaintenanceForm;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.BusMaintenanceRepository;
import com.transitflow.repository.BusRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Service managing bus fleet lifecycle and maintenance tracking.
 * OOP Concept: Encapsulation (status modification restricted to intention methods) and Audit Integration.
 */
@Service
@Transactional
public class BusService {

    private static final Logger log = LoggerFactory.getLogger(BusService.class);

    private final BusRepository busRepository;
    private final BusMaintenanceRepository maintenanceRepository;
    private final AuditService auditService;

    public BusService(BusRepository busRepository,
                      BusMaintenanceRepository maintenanceRepository,
                      AuditService auditService) {
        this.busRepository = busRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.auditService = auditService;
    }

    /**
     * Registers a new bus vehicle in the fleet.
     * OOP Concept: Domain Validation and Encapsulation.
     */
    public Bus createBus(BusForm form, Long actorUserId) {
        if (busRepository.existsByRegistrationNumber(form.registrationNumber())) {
            throw new ConflictException("Bus registration number already exists: " + form.registrationNumber());
        }

        Bus bus = new Bus(form.registrationNumber(), form.category(), form.capacity(), form.seatsPerRow(), form.amenities());
        Bus saved = busRepository.save(bus);

        auditService.record(actorUserId, "CREATE", "Bus", saved.getId(),
                "Registered bus " + saved.getRegistrationNumber() + " (" + saved.getCategory() + ")");
        log.info("Created bus: {} ID: {}", saved.getRegistrationNumber(), saved.getId());
        return saved;
    }

    /**
     * Updates fleet specifications for an existing bus.
     */
    public Bus updateBus(Long id, BusForm form, Long actorUserId) {
        Bus bus = getBusById(id);

        if (!bus.getRegistrationNumber().equalsIgnoreCase(form.registrationNumber())
                && busRepository.existsByRegistrationNumber(form.registrationNumber())) {
            throw new ConflictException("Bus registration number already exists: " + form.registrationNumber());
        }

        bus.updateDetails(form.category(), form.capacity(), form.seatsPerRow(), form.amenities());
        Bus updated = busRepository.save(bus);

        auditService.record(actorUserId, "UPDATE", "Bus", updated.getId(),
                "Updated bus specifications for " + updated.getRegistrationNumber());
        log.info("Updated bus specifications ID: {}", id);
        return updated;
    }

    /**
     * Changes operational status of a bus.
     */
    public void changeStatus(Long id, BusStatus status, Long actorUserId) {
        Bus bus = getBusById(id);
        if (status == BusStatus.OPERATIONAL) {
            bus.markOperational();
        } else if (status == BusStatus.UNDER_MAINTENANCE) {
            bus.markUnderMaintenance();
        } else if (status == BusStatus.INACTIVE) {
            bus.deactivate();
        }
        busRepository.save(bus);
        auditService.record(actorUserId, "STATUS_CHANGE", "Bus", id, "Changed status to " + status);
        log.info("Changed bus ID {} status to {}", id, status);
    }

    /**
     * Deactivates a bus vehicle.
     */
    public void deactivateBus(Long id, Long actorUserId) {
        changeStatus(id, BusStatus.INACTIVE, actorUserId);
    }

    /**
     * Records new scheduled maintenance for a bus and automatically marks it UNDER_MAINTENANCE.
     */
    public BusMaintenance addMaintenance(Long busId, BusMaintenanceForm form, Long actorUserId) {
        Bus bus = getBusById(busId);
        BusMaintenance maintenance = new BusMaintenance(bus, form.startDate(), form.endDate(), form.description(), form.cost());

        bus.addMaintenanceRecord(maintenance);
        BusMaintenance saved = maintenanceRepository.save(maintenance);
        busRepository.save(bus);

        auditService.record(actorUserId, "MAINTENANCE_LOG", "Bus", busId,
                "Logged maintenance: " + form.description() + " (Cost: " + form.cost() + ")");
        log.info("Added maintenance log ID {} for bus ID {}", saved.getId(), busId);
        return saved;
    }

    /**
     * Completes maintenance and returns bus to operational status.
     */
    public void completeMaintenance(Long maintenanceId, LocalDate endDate, Long actorUserId) {
        BusMaintenance maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found ID: " + maintenanceId));

        maintenance.completeMaintenance(endDate);
        maintenanceRepository.save(maintenance);

        Bus bus = maintenance.getBus();
        bus.markOperational();
        busRepository.save(bus);

        auditService.record(actorUserId, "MAINTENANCE_COMPLETE", "Bus", bus.getId(),
                "Completed maintenance ID " + maintenanceId);
        log.info("Completed maintenance ID {} for bus ID {}", maintenanceId, bus.getId());
    }

    @Transactional(readOnly = true)
    public Bus getBusById(Long id) {
        return busRepository.findByIdWithMaintenance(id)
                .or(() -> busRepository.findById(id))
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Bus> listAllBuses() {
        return busRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Bus> listOperationalBuses() {
        return busRepository.findByStatus(BusStatus.OPERATIONAL);
    }

    @Transactional(readOnly = true)
    public List<Bus> listByCategory(BusCategory category) {
        return busRepository.findByCategory(category);
    }
}
