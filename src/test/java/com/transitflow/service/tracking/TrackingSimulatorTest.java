package com.transitflow.service.tracking;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.*;
import com.transitflow.repository.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TrackingSimulator Telemetry Interpolation Tests")
class TrackingSimulatorTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private TrackingService trackingService;

    private Clock clock;
    private TrackingSimulator simulator;
    private Trip trip;

    private final LocalDateTime departure = LocalDateTime.of(2026, 6, 1, 8, 0);

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(departure.atZone(ZoneId.of("Asia/Kolkata")).toInstant(), ZoneId.of("Asia/Kolkata"));
        simulator = new TrackingSimulator(tripRepository, trackingService, clock);

        Route route = new Route("BLR-MYS", "Bengaluru", "Mysuru", new BigDecimal("150.00"), 120);
        ReflectionTestUtils.setField(route, "id", 1L);

        BusStop s1 = new BusStop("Stop A", 1, BigDecimal.ZERO, 0, 10.0, 70.0);
        BusStop s2 = new BusStop("Stop B", 2, new BigDecimal("150.00"), 120, 20.0, 80.0);
        route.addStop(s1);
        route.addStop(s2);

        Bus bus = new Bus("KA-01-9999", BusCategory.AC, 40, 4, "WiFi");
        Driver driver = new Driver("Pilot 1", "p1@bus.com", "pass", "9988112233", "DL-9999", LocalDate.now().plusYears(1));

        trip = new Trip(null, route, bus, driver, departure.toLocalDate(), departure, departure.plusMinutes(120));
        ReflectionTestUtils.setField(trip, "id", 50L);
        trip.changeStatus(TripStatus.BOARDING);
        trip.changeStatus(TripStatus.DEPARTED);
    }

    @Test
    @DisplayName("Should interpolate coordinates midpoint at 50% elapsed time")
    void shouldInterpolateMidpoint() {
        // 60 mins into 120 min journey -> exactly halfway
        LocalDateTime now = departure.plusMinutes(60);

        simulator.simulateTripProgress(trip, now);

        ArgumentCaptor<Double> latCaptor = ArgumentCaptor.forClass(Double.class);
        ArgumentCaptor<Double> lonCaptor = ArgumentCaptor.forClass(Double.class);
        ArgumentCaptor<Integer> orderCaptor = ArgumentCaptor.forClass(Integer.class);

        verify(trackingService).recordLocation(
                eq(50L),
                latCaptor.capture(),
                lonCaptor.capture(),
                anyDouble(),
                orderCaptor.capture(),
                isNull()
        );

        // Halfway between (10.0, 70.0) and (20.0, 80.0) is (15.0, 75.0)
        assertEquals(15.0, latCaptor.getValue(), 0.001);
        assertEquals(75.0, lonCaptor.getValue(), 0.001);
        assertEquals(1, orderCaptor.getValue());
    }

    @Test
    @DisplayName("Should position vehicle at terminal destination when elapsed >= total duration")
    void shouldPositionAtTerminalWhenJourneyComplete() {
        LocalDateTime now = departure.plusMinutes(150); // past 120m duration

        simulator.simulateTripProgress(trip, now);

        ArgumentCaptor<Double> latCaptor = ArgumentCaptor.forClass(Double.class);
        ArgumentCaptor<Double> lonCaptor = ArgumentCaptor.forClass(Double.class);
        ArgumentCaptor<Integer> orderCaptor = ArgumentCaptor.forClass(Integer.class);

        verify(trackingService).recordLocation(
                eq(50L),
                latCaptor.capture(),
                lonCaptor.capture(),
                eq(0.0),
                orderCaptor.capture(),
                isNull()
        );

        assertEquals(20.0, latCaptor.getValue(), 0.001);
        assertEquals(80.0, lonCaptor.getValue(), 0.001);
        assertEquals(2, orderCaptor.getValue());
    }
}
