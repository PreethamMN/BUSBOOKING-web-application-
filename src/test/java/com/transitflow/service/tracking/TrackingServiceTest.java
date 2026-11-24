package com.transitflow.service.tracking;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.*;
import com.transitflow.dto.tracking.StopProgressState;
import com.transitflow.dto.tracking.TripTrackingDto;
import com.transitflow.event.TripDelayedEvent;
import com.transitflow.repository.BusLocationRepository;
import com.transitflow.repository.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TrackingService ETA and Live Telemetry Tests")
class TrackingServiceTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private BusLocationRepository busLocationRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private Clock clock;
    private AppProperties appProperties;
    private DefaultTrackingService trackingService;

    private Route route;
    private Bus bus;
    private Driver driver;
    private Trip trip;

    private final LocalDateTime departureTime = LocalDateTime.of(2026, 6, 1, 10, 0);
    private final LocalDateTime arrivalTime = LocalDateTime.of(2026, 6, 1, 13, 0);

    @BeforeEach
    void setUp() {
        // Fix clock at departure time: 2026-06-01 10:00:00
        Instant instant = departureTime.atZone(ZoneId.of("Asia/Kolkata")).toInstant();
        clock = Clock.fixed(instant, ZoneId.of("Asia/Kolkata"));

        appProperties = new AppProperties(
                "Asia/Kolkata",
                null,
                null,
                null,
                new AppProperties.TrackingProperties(true, 15), // 15 minutes threshold
                null
        );

        trackingService = new DefaultTrackingService(
                tripRepository,
                busLocationRepository,
                eventPublisher,
                clock,
                appProperties
        );

        route = new Route("BLR-MYS", "Bengaluru", "Mysuru", new BigDecimal("150.00"), 180);
        ReflectionTestUtils.setField(route, "id", 1L);

        BusStop stop1 = new BusStop("Bengaluru Central", 1, BigDecimal.ZERO, 0, 12.9716, 77.5946);
        BusStop stop2 = new BusStop("Mandya Junction", 2, new BigDecimal("100.00"), 100, 12.5244, 76.8958);
        BusStop stop3 = new BusStop("Mysuru Suburb", 3, new BigDecimal("150.00"), 180, 12.2958, 76.6394);

        route.addStop(stop1);
        route.addStop(stop2);
        route.addStop(stop3);

        bus = new Bus("KA-01-F-1234", BusCategory.AC, 40, 4, "AC, WiFi");
        ReflectionTestUtils.setField(bus, "id", 1L);

        driver = new Driver("Ramesh Pilot", "ramesh@driver.com", "pass", "9988776655", "DL-2024", LocalDate.now().plusYears(2));
        ReflectionTestUtils.setField(driver, "id", 10L);

        trip = new Trip(null, route, bus, driver, departureTime.toLocalDate(), departureTime, arrivalTime);
        ReflectionTestUtils.setField(trip, "id", 100L);
    }

    @Test
    @DisplayName("Should reject location posting when driver is not assigned to trip")
    void shouldRejectUnauthorizedDriver() {
        when(tripRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));

        assertThrows(AccessDeniedException.class, () ->
                trackingService.recordLocation(100L, 12.9716, 77.5946, 50.0, 1, 999L)); // driver ID 999 != 10
    }

    @Test
    @DisplayName("Should successfully record telemetry for assigned driver")
    void shouldRecordLocationForAssignedDriver() {
        when(tripRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));
        when(busLocationRepository.save(any(BusLocation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        BusLocation recorded = trackingService.recordLocation(100L, 12.9716, 77.5946, 45.0, 1, 10L);

        assertNotNull(recorded);
        assertEquals(12.9716, recorded.getLatitude());
        assertEquals(77.5946, recorded.getLongitude());
        assertEquals(45.0, recorded.getSpeedKmh());
        assertEquals(1, recorded.getLastStopOrder());
        verify(busLocationRepository).save(any(BusLocation.class));
    }

    @Test
    @DisplayName("Should validate latitude and longitude boundaries")
    void shouldValidateCoordinates() {
        when(tripRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));

        assertThrows(IllegalArgumentException.class, () ->
                trackingService.recordLocation(100L, 95.0, 77.0, 0.0, 1, 10L));

        assertThrows(IllegalArgumentException.class, () ->
                trackingService.recordLocation(100L, 12.0, 185.0, 0.0, 1, 10L));
    }

    @Test
    @DisplayName("Should trigger TripDelayedEvent and set status DELAYED when delay exceeds threshold")
    void shouldTriggerDelayNotification() {
        // Departure: 10:00. Stop 2 scheduled arrival: 10:00 + 100m = 11:40.
        // If bus arrives at Stop 2 at 12:00, delay is 20 mins (> 15m threshold).
        LocalDateTime lateArrival = LocalDateTime.of(2026, 6, 1, 12, 0);
        Clock lateClock = Clock.fixed(lateArrival.atZone(ZoneId.of("Asia/Kolkata")).toInstant(), ZoneId.of("Asia/Kolkata"));

        DefaultTrackingService lateTrackingService = new DefaultTrackingService(
                tripRepository, busLocationRepository, eventPublisher, lateClock, appProperties
        );

        when(tripRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));
        when(busLocationRepository.save(any(BusLocation.class))).thenAnswer(inv -> inv.getArgument(0));

        lateTrackingService.recordLocation(100L, 12.5244, 76.8958, 40.0, 2, 10L);

        // Status should transition to DELAYED
        assertEquals(TripStatus.DELAYED, trip.getStatus());
        assertTrue(trip.isDelayNotified());

        ArgumentCaptor<TripDelayedEvent> eventCaptor = ArgumentCaptor.forClass(TripDelayedEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        TripDelayedEvent event = eventCaptor.getValue();
        assertEquals(100L, event.tripId());
        assertEquals(20, event.delayMinutes());

        // Second telemetry ping should NOT re-dispatch the event (at-most-once deduplication)
        lateTrackingService.recordLocation(100L, 12.5244, 76.8958, 40.0, 2, 10L);
        verify(eventPublisher, times(1)).publishEvent(any(TripDelayedEvent.class));
    }

    @Test
    @DisplayName("Should compute correct stop progress states and proportional ETAs")
    void shouldComputeStopProgress() {
        // Departed trip, clock at 10:30 (30 mins elapsed)
        LocalDateTime current = departureTime.plusMinutes(30);
        Clock midClock = Clock.fixed(current.atZone(ZoneId.of("Asia/Kolkata")).toInstant(), ZoneId.of("Asia/Kolkata"));

        DefaultTrackingService midTrackingService = new DefaultTrackingService(
                tripRepository, busLocationRepository, eventPublisher, midClock, appProperties
        );

        when(tripRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));
        BusLocation latestLoc = new BusLocation(trip, 12.8, 77.2, 50.0, 1, current);
        when(busLocationRepository.findFirstByTripIdOrderByRecordedAtDesc(100L))
                .thenReturn(Optional.of(latestLoc));

        TripTrackingDto tracking = midTrackingService.getTripTracking(100L);

        assertNotNull(tracking);
        assertEquals(100L, tracking.tripId());
        assertEquals("KA-01-F-1234", tracking.busRegistration());
        assertEquals(3, tracking.stops().size());

        // Stop 1 was passed
        assertEquals(StopProgressState.PASSED, tracking.stops().get(0).state());

        // Stop 2 is next upcoming/current
        assertEquals(StopProgressState.CURRENT, tracking.stops().get(1).state());

        // Stop 3 is upcoming
        assertEquals(StopProgressState.UPCOMING, tracking.stops().get(2).state());
    }
}
