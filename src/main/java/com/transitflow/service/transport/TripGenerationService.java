package com.transitflow.service.transport;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.model.Schedule;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.TripSeat;
import com.transitflow.exception.BusinessRuleException;
import com.transitflow.repository.ScheduleRepository;
import com.transitflow.repository.TripRepository;
import com.transitflow.repository.TripSeatRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Idempotent batch trip generation engine per PRD §6.6 and §14 rule 4.
 * Generates forward journey instances with individual seat layouts from active schedules,
 * isolating each schedule's batch into its own transaction when a transaction manager is present.
 */
@Service
public class TripGenerationService {

    private static final Logger log = LoggerFactory.getLogger(TripGenerationService.class);

    private final ScheduleRepository scheduleRepository;
    private final TripRepository tripRepository;
    private final TripSeatRepository tripSeatRepository;
    private final AssignmentValidator assignmentValidator;
    private final SeatLayoutGenerator seatLayoutGenerator;
    private final AppProperties appProperties;
    private final Clock clock;
    private final AuditService auditService;
    private final TransactionTemplate requiresNewTxTemplate;

    @Autowired
    public TripGenerationService(ScheduleRepository scheduleRepository,
                                 TripRepository tripRepository,
                                 TripSeatRepository tripSeatRepository,
                                 AssignmentValidator assignmentValidator,
                                 SeatLayoutGenerator seatLayoutGenerator,
                                 AppProperties appProperties,
                                 Clock clock,
                                 AuditService auditService,
                                 @Autowired(required = false) PlatformTransactionManager transactionManager) {
        this.scheduleRepository = scheduleRepository;
        this.tripRepository = tripRepository;
        this.tripSeatRepository = tripSeatRepository;
        this.assignmentValidator = assignmentValidator;
        this.seatLayoutGenerator = seatLayoutGenerator;
        this.appProperties = appProperties;
        this.clock = clock;
        this.auditService = auditService;
        if (transactionManager != null) {
            this.requiresNewTxTemplate = new TransactionTemplate(transactionManager);
            this.requiresNewTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        } else {
            this.requiresNewTxTemplate = null;
        }
    }

    public TripGenerationService(ScheduleRepository scheduleRepository,
                                 TripRepository tripRepository,
                                 TripSeatRepository tripSeatRepository,
                                 AssignmentValidator assignmentValidator,
                                 SeatLayoutGenerator seatLayoutGenerator,
                                 AppProperties appProperties,
                                 Clock clock,
                                 AuditService auditService) {
        this(scheduleRepository, tripRepository, tripSeatRepository, assignmentValidator,
                seatLayoutGenerator, appProperties, clock, auditService, null);
    }

    public record GenerationSummary(int generatedCount, int skippedCount, List<String> warnings) {}

    public GenerationSummary generateTrips(Long actorUserId) {
        LocalDate today = LocalDate.now(clock);
        int daysAhead = appProperties.trips().generateDaysAhead();
        LocalDate endDate = today.plusDays(daysAhead);

        log.info("Starting trip generation from {} to {} (ahead: {} days)", today, endDate, daysAhead);

        List<Schedule> activeSchedules = scheduleRepository.findAllActiveWithDetails();
        int generatedCount = 0;
        int skippedCount = 0;
        List<String> warnings = new ArrayList<>();

        for (Schedule schedule : activeSchedules) {
            GenerationSummary batch = requiresNewTxTemplate != null
                    ? requiresNewTxTemplate.execute(status -> generateForSchedule(schedule, today, endDate))
                    : generateForSchedule(schedule, today, endDate);
            if (batch != null) {
                generatedCount += batch.generatedCount();
                skippedCount += batch.skippedCount();
                warnings.addAll(batch.warnings());
            }
        }

        if (actorUserId != null) {
            auditService.record(actorUserId, "GENERATE_TRIPS", "TripBatch", null,
                    "Generated " + generatedCount + " trips, skipped " + skippedCount + ", warnings: " + warnings.size());
        }

        log.info("Trip generation finished: {} created, {} skipped/existing, {} warnings",
                generatedCount, skippedCount, warnings.size());
        return new GenerationSummary(generatedCount, skippedCount, warnings);
    }

    private GenerationSummary generateForSchedule(Schedule schedule, LocalDate today, LocalDate endDate) {
        int generatedCount = 0;
        int skippedCount = 0;
        List<String> warnings = new ArrayList<>();

        LocalDate current = today;
        while (!current.isAfter(endDate)) {
            if (schedule.isValidOn(current) && schedule.runsOn(current.getDayOfWeek())) {
                if (tripRepository.existsByScheduleIdAndTripDate(schedule.getId(), current)) {
                    skippedCount++;
                } else {
                    LocalDateTime departureAt = LocalDateTime.of(current, schedule.getDepartureTime());
                    LocalDateTime arrivalAt = departureAt.plusMinutes(schedule.getRoute().getEstDurationMinutes());

                    try {
                        assignmentValidator.validate(schedule.getDefaultBus(), schedule.getDefaultDriver(),
                                current, departureAt, arrivalAt, null);

                        Trip trip = new Trip(schedule, schedule.getRoute(), schedule.getDefaultBus(),
                                schedule.getDefaultDriver(), current, departureAt, arrivalAt);
                        Trip savedTrip = tripRepository.save(trip);

                        List<String> seatNumbers = seatLayoutGenerator.generateSeatNumbers(
                                schedule.getDefaultBus().getCapacity(),
                                schedule.getDefaultBus().getSeatsPerRow()
                        );

                        List<TripSeat> seats = seatNumbers.stream()
                                .map(seatNumber -> new TripSeat(savedTrip, seatNumber))
                                .toList();
                        tripSeatRepository.saveAll(seats);

                        generatedCount++;
                    } catch (BusinessRuleException ex) {
                        String warn = "Schedule " + schedule.getId() + " (" + schedule.getRoute().getCode() +
                                ") on " + current + " skipped: " + ex.getMessage();
                        log.warn(warn);
                        warnings.add(warn);
                        skippedCount++;
                    }
                }
            }
            current = current.plusDays(1);
        }

        return new GenerationSummary(generatedCount, skippedCount, warnings);
    }
}
