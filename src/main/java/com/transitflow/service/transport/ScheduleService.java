package com.transitflow.service.transport;

import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Schedule;
import com.transitflow.dto.ScheduleForm;
import com.transitflow.exception.BusNotOperationalException;
import com.transitflow.exception.DriverUnavailableException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.BusRepository;
import com.transitflow.repository.DriverRepository;
import com.transitflow.repository.RouteRepository;
import com.transitflow.repository.ScheduleRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Service managing recurring bus operational schedules.
 */
@Service
@Transactional
public class ScheduleService {

    private static final Logger log = LoggerFactory.getLogger(ScheduleService.class);

    private final ScheduleRepository scheduleRepository;
    private final RouteRepository routeRepository;
    private final BusRepository busRepository;
    private final DriverRepository driverRepository;
    private final AuditService auditService;

    public ScheduleService(ScheduleRepository scheduleRepository,
                           RouteRepository routeRepository,
                           BusRepository busRepository,
                           DriverRepository driverRepository,
                           AuditService auditService) {
        this.scheduleRepository = scheduleRepository;
        this.routeRepository = routeRepository;
        this.busRepository = busRepository;
        this.driverRepository = driverRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Schedule> listAllSchedules() {
        return scheduleRepository.findAllWithDetails();
    }

    @Transactional(readOnly = true)
    public List<Schedule> listActiveSchedules() {
        return scheduleRepository.findAllActiveWithDetails();
    }

    @Transactional(readOnly = true)
    public Optional<Schedule> findById(Long id) {
        return scheduleRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Schedule getRequiredSchedule(Long id) {
        return scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with ID: " + id));
    }

    public Schedule createSchedule(ScheduleForm form, Long actorUserId) {
        validateForm(form);

        Route route = routeRepository.findById(form.routeId())
                .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + form.routeId()));
        Bus bus = busRepository.findById(form.defaultBusId())
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found: " + form.defaultBusId()));
        Driver driver = driverRepository.findById(form.defaultDriverId())
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found: " + form.defaultDriverId()));

        if (!bus.isOperational()) {
            throw new BusNotOperationalException("Default bus " + bus.getRegistrationNumber() + " is not operational");
        }
        if (!driver.getAvailability().name().equals("AVAILABLE")) {
            throw new DriverUnavailableException("Default driver " + driver.getFullName() + " is currently " + driver.getAvailability());
        }

        Schedule schedule = new Schedule(route, bus, driver, form.departureTime(), form.daysOfWeek(),
                form.validFrom(), form.validTo());
        Schedule saved = scheduleRepository.save(schedule);

        auditService.record(actorUserId, "CREATE", "Schedule", saved.getId(),
                "Created schedule for route " + route.getCode() + " at " + form.departureTime());
        log.info("Created schedule ID {} for route {}", saved.getId(), route.getCode());
        return saved;
    }

    public Schedule updateSchedule(Long id, ScheduleForm form, Long actorUserId) {
        validateForm(form);
        Schedule schedule = getRequiredSchedule(id);

        Route route = routeRepository.findById(form.routeId())
                .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + form.routeId()));
        Bus bus = busRepository.findById(form.defaultBusId())
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found: " + form.defaultBusId()));
        Driver driver = driverRepository.findById(form.defaultDriverId())
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found: " + form.defaultDriverId()));

        schedule.update(route, bus, driver, form.departureTime(), form.daysOfWeek(),
                form.validFrom(), form.validTo());
        Schedule saved = scheduleRepository.save(schedule);

        auditService.record(actorUserId, "UPDATE", "Schedule", saved.getId(),
                "Updated schedule ID " + saved.getId() + " for route " + route.getCode());
        log.info("Updated schedule ID {}", saved.getId());
        return saved;
    }

    public void deactivateSchedule(Long id, Long actorUserId) {
        Schedule schedule = getRequiredSchedule(id);
        schedule.deactivate();
        scheduleRepository.save(schedule);

        auditService.record(actorUserId, "DEACTIVATE", "Schedule", schedule.getId(),
                "Deactivated schedule ID " + schedule.getId());
        log.info("Deactivated schedule ID {}", schedule.getId());
    }

    private void validateForm(ScheduleForm form) {
        if (form.validFrom().isAfter(form.validTo())) {
            throw new ValidationException("Validity start date cannot be after end date");
        }
    }
}
