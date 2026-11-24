package com.transitflow.service.transport;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.*;
import com.transitflow.repository.ScheduleRepository;
import com.transitflow.repository.TripRepository;
import com.transitflow.repository.TripSeatRepository;
import com.transitflow.service.report.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripGenerationServiceTest {

    @Mock
    private ScheduleRepository scheduleRepository;

    @Mock
    private TripRepository tripRepository;

    @Mock
    private TripSeatRepository tripSeatRepository;

    @Mock
    private AssignmentValidator assignmentValidator;

    @Mock
    private AuditService auditService;

    private TripGenerationService tripGenerationService;
    private Schedule schedule;

    @BeforeEach
    void setUp() {
        // Fixed Clock: Wednesday 2026-11-25
        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneId.of("Asia/Kolkata"));
        AppProperties properties = new AppProperties("Asia/Kolkata", null,
                new AppProperties.TripProperties(2, 30), // Generate 2 days ahead
                null, null, null);

        SeatLayoutGenerator layoutGenerator = new SeatLayoutGenerator();
        tripGenerationService = new TripGenerationService(scheduleRepository, tripRepository, tripSeatRepository,
                assignmentValidator, layoutGenerator, properties, fixedClock, auditService);

        Route route = new Route("RT-1", "Origin", "Destination", new BigDecimal("100.00"), 120);
        Bus bus = new Bus("KA-01-F-1111", BusCategory.AC, 4, 2, "WiFi");
        Driver driver = new Driver("Ramesh", "ramesh@transitflow.dev", "hash", "9876543210", "DL-111", LocalDate.of(2028, 1, 1));

        schedule = new Schedule(route, bus, driver, LocalTime.of(8, 0),
                EnumSet.of(DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31));
    }

    @Test
    @DisplayName("Trip generation creates trips and seats, and subsequent run is idempotent")
    void generateTrips_isIdempotent() {
        when(scheduleRepository.findAllActiveWithDetails()).thenReturn(List.of(schedule));
        when(tripRepository.existsByScheduleIdAndTripDate(any(), any())).thenReturn(false);
        when(tripRepository.save(any(Trip.class))).thenAnswer(inv -> inv.getArgument(0));

        // First run: generates trips
        TripGenerationService.GenerationSummary run1 = tripGenerationService.generateTrips(1L);
        // Days checked: Wed (2026-11-25), Thu (2026-11-26), Fri (2026-11-27). Wed & Thu match schedule days.
        assertThat(run1.generatedCount()).isEqualTo(2);

        verify(tripRepository, times(2)).save(any(Trip.class));
        verify(tripSeatRepository, times(2)).saveAll(anyList());

        // Second run: existing trips are skipped (idempotent)
        when(tripRepository.existsByScheduleIdAndTripDate(any(), any())).thenReturn(true);
        TripGenerationService.GenerationSummary run2 = tripGenerationService.generateTrips(1L);

        assertThat(run2.generatedCount()).isZero();
        assertThat(run2.skippedCount()).isEqualTo(2);
    }
}
