package com.transitflow.service.tracking;

import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Trip;
import com.transitflow.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Scheduled telemetry background simulator for live vehicle tracking per PRD §6.11 and §14.
 * Simulates real-time geographic vehicle motion along route stops for active DEPARTED trips.
 */
@Component
@ConditionalOnProperty(name = "transitflow.tracking.simulator-enabled", havingValue = "true")
public class TrackingSimulator {

    private static final Logger log = LoggerFactory.getLogger(TrackingSimulator.class);

    private final TripRepository tripRepository;
    private final TrackingService trackingService;
    private final Clock clock;

    public TrackingSimulator(TripRepository tripRepository,
                             TrackingService trackingService,
                             Clock clock) {
        this.tripRepository = tripRepository;
        this.trackingService = trackingService;
        this.clock = clock;
    }

    @Scheduled(fixedRate = 30000)
    public void simulateActiveTrips() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Trip> activeTrips = tripRepository.findAll().stream()
                .filter(t -> t.getStatus() == TripStatus.DEPARTED || t.getStatus() == TripStatus.DELAYED)
                .toList();

        if (activeTrips.isEmpty()) {
            return;
        }

        log.debug("Simulating telemetry for {} active trips at {}", activeTrips.size(), now);

        for (Trip trip : activeTrips) {
            try {
                simulateTripProgress(trip, now);
            } catch (Exception ex) {
                log.warn("Failed to simulate telemetry for trip {}: {}", trip.getId(), ex.getMessage());
            }
        }
    }

    public void simulateTripProgress(Trip trip, LocalDateTime now) {
        List<BusStop> stops = trip.getRoute().getStops().stream()
                .sorted(Comparator.comparingInt(BusStop::getStopOrder))
                .toList();

        if (stops.isEmpty()) {
            return;
        }

        long elapsedMinutes = Math.max(0, Duration.between(trip.getDepartureAt(), now).toMinutes());
        int totalRouteDuration = trip.getRoute().getEstDurationMinutes();

        if (stops.size() == 1 || elapsedMinutes >= totalRouteDuration) {
            BusStop lastStop = stops.get(stops.size() - 1);
            double lat = lastStop.getLatitude() != null ? lastStop.getLatitude() : 12.9716;
            double lon = lastStop.getLongitude() != null ? lastStop.getLongitude() : 77.5946;
            trackingService.recordLocation(trip.getId(), lat, lon, 0.0, lastStop.getStopOrder(), null);
            return;
        }

        BusStop stopA = stops.get(0);
        BusStop stopB = stops.get(1);

        for (int i = 0; i < stops.size() - 1; i++) {
            if (stops.get(i).getMinutesFromDeparture() <= elapsedMinutes) {
                stopA = stops.get(i);
                stopB = stops.get(i + 1);
            }
        }

        int segStartMin = stopA.getMinutesFromDeparture();
        int segEndMin = stopB.getMinutesFromDeparture();
        int segDuration = Math.max(1, segEndMin - segStartMin);

        double fraction = Math.min(1.0, Math.max(0.0, (double) (elapsedMinutes - segStartMin) / segDuration));

        double latA = stopA.getLatitude() != null ? stopA.getLatitude() : 12.9716;
        double lonA = stopA.getLongitude() != null ? stopA.getLongitude() : 77.5946;
        double latB = stopB.getLatitude() != null ? stopB.getLatitude() : 13.0827;
        double lonB = stopB.getLongitude() != null ? stopB.getLongitude() : 80.2707;

        double currentLat = latA + fraction * (latB - latA);
        double currentLon = lonA + fraction * (lonB - lonA);
        double speedKmh = 50.0 + (Math.sin(elapsedMinutes) * 10.0);

        trackingService.recordLocation(trip.getId(), currentLat, currentLon, Math.max(20.0, speedKmh), stopA.getStopOrder(), null);
    }
}
