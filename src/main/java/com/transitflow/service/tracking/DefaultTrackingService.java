package com.transitflow.service.tracking;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.BusLocation;
import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.tracking.StopProgress;
import com.transitflow.dto.tracking.StopProgressState;
import com.transitflow.dto.tracking.TripTrackingDto;
import com.transitflow.event.TripDelayedEvent;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.BusLocationRepository;
import com.transitflow.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Default implementation of TrackingService providing real-time location telemetry ingestion,
 * dynamic ETA computation, and automated delay alert broadcasting per PRD §6.11, §6.12, and §10.
 *
 * <p>ETA Prediction Formula:
 * For each remaining stop along an active trip trajectory:
 * {@code ETA = now + (remaining scheduled minutes) * (actual elapsed minutes / scheduled elapsed minutes)}
 * where:
 * <ul>
 *   <li>{@code actual elapsed} = Duration between trip departure time and current clock time</li>
 *   <li>{@code scheduled elapsed} = Scheduled minutes from departure to the last recorded passed stop</li>
 *   <li>Pacing ratio {@code actual / scheduled} reflects real-time traffic impedance and congestion</li>
 * </ul>
 */
@Service
@Transactional
public class DefaultTrackingService implements TrackingService {

    private static final Logger log = LoggerFactory.getLogger(DefaultTrackingService.class);

    private final TripRepository tripRepository;
    private final BusLocationRepository busLocationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;
    private final AppProperties appProperties;

    public DefaultTrackingService(TripRepository tripRepository,
                                  BusLocationRepository busLocationRepository,
                                  ApplicationEventPublisher eventPublisher,
                                  Clock clock,
                                  AppProperties appProperties) {
        this.tripRepository = Objects.requireNonNull(tripRepository, "TripRepository cannot be null");
        this.busLocationRepository = Objects.requireNonNull(busLocationRepository, "BusLocationRepository cannot be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "ApplicationEventPublisher cannot be null");
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
        this.appProperties = Objects.requireNonNull(appProperties, "AppProperties cannot be null");
    }

    @Override
    public BusLocation recordLocation(Long tripId, double latitude, double longitude, Double speedKmh, Integer lastStopOrder, Long driverUserId) {
        Trip trip = tripRepository.findByIdWithDetails(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with ID: " + tripId));

        if (driverUserId != null && !trip.getDriver().getId().equals(driverUserId)) {
            throw new AccessDeniedException("Driver is not assigned to trip ID: " + tripId);
        }

        if (latitude < -90.0 || latitude > 90.0) {
            throw new IllegalArgumentException("Latitude must be between -90.0 and 90.0");
        }
        if (longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("Longitude must be between -180.0 and 180.0");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        BusLocation location = new BusLocation(trip, latitude, longitude, speedKmh, lastStopOrder, now);
        BusLocation saved = busLocationRepository.save(location);

        evaluateDelayAndNotify(trip, lastStopOrder, now);

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public TripTrackingDto getTripTracking(Long tripId) {
        Trip trip = tripRepository.findByIdWithDetails(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with ID: " + tripId));

        Optional<BusLocation> latestLocationOpt = busLocationRepository.findFirstByTripIdOrderByRecordedAtDesc(tripId);
        LocalDateTime now = LocalDateTime.now(clock);

        Route route = trip.getRoute();
        List<BusStop> sortedStops = route.getStops().stream()
                .sorted(Comparator.comparingInt(BusStop::getStopOrder))
                .toList();

        Integer lastPassedOrder = latestLocationOpt.map(BusLocation::getLastStopOrder).orElse(null);

        // Determine pacing factor and actual vs scheduled elapsed time
        long actualElapsedMinutes = Math.max(0, Duration.between(trip.getDepartureAt(), now).toMinutes());
        long scheduledElapsedMinutes = 0;

        if (lastPassedOrder != null && lastPassedOrder > 0) {
            for (BusStop s : sortedStops) {
                if (s.getStopOrder() == lastPassedOrder) {
                    scheduledElapsedMinutes = s.getMinutesFromDeparture();
                    break;
                }
            }
        }

        double paceRatio = 1.0;
        if (scheduledElapsedMinutes > 0 && actualElapsedMinutes > 0) {
            paceRatio = Math.min(3.0, Math.max(1.0, (double) actualElapsedMinutes / (double) scheduledElapsedMinutes));
        }

        List<StopProgress> progressList = new ArrayList<>();
        LocalDateTime finalEstimatedArrival = trip.getArrivalAt();

        for (BusStop stop : sortedStops) {
            LocalDateTime scheduledArrival = trip.getDepartureAt().plusMinutes(stop.getMinutesFromDeparture());
            StopProgressState state;

            if (trip.getStatus() == TripStatus.COMPLETED) {
                state = StopProgressState.PASSED;
            } else if (lastPassedOrder != null) {
                if (stop.getStopOrder() < lastPassedOrder) {
                    state = StopProgressState.PASSED;
                } else if (stop.getStopOrder() == lastPassedOrder) {
                    state = (stop.getStopOrder() == sortedStops.size()) ? StopProgressState.CURRENT : StopProgressState.PASSED;
                } else if (stop.getStopOrder() == lastPassedOrder + 1) {
                    state = StopProgressState.CURRENT;
                } else {
                    state = StopProgressState.UPCOMING;
                }
            } else {
                if (now.isBefore(trip.getDepartureAt())) {
                    state = (stop.getStopOrder() == 1) ? StopProgressState.CURRENT : StopProgressState.UPCOMING;
                } else if (scheduledArrival.isBefore(now.minusMinutes(10))) {
                    state = StopProgressState.PASSED;
                } else if (scheduledArrival.isAfter(now.plusMinutes(15))) {
                    state = StopProgressState.UPCOMING;
                } else {
                    state = StopProgressState.CURRENT;
                }
            }

            LocalDateTime estimatedArrival;
            if (state == StopProgressState.PASSED) {
                estimatedArrival = scheduledArrival;
            } else {
                long remainingScheduledMin = Math.max(0, stop.getMinutesFromDeparture() - scheduledElapsedMinutes);
                long remainingEstMin = Math.round(remainingScheduledMin * paceRatio);
                estimatedArrival = now.isAfter(trip.getDepartureAt()) ? now.plusMinutes(remainingEstMin) : scheduledArrival;
            }

            long stopDelayMinutes = Math.max(0, Duration.between(scheduledArrival, estimatedArrival).toMinutes());

            progressList.add(new StopProgress(
                    stop.getStopOrder(),
                    stop.getStopName(),
                    stop.getDistanceFromSourceKm() != null ? stop.getDistanceFromSourceKm() : BigDecimal.ZERO,
                    stop.getMinutesFromDeparture(),
                    scheduledArrival,
                    estimatedArrival,
                    state,
                    stop.getLatitude(),
                    stop.getLongitude(),
                    stopDelayMinutes
            ));

            if (stop.getStopOrder() == sortedStops.size()) {
                finalEstimatedArrival = estimatedArrival;
            }
        }

        int tripDelayMinutes = (int) Math.max(0, Duration.between(trip.getArrivalAt(), finalEstimatedArrival).toMinutes());

        return new TripTrackingDto(
                trip.getId(),
                route.getCode(),
                route.getSource() + " to " + route.getDestination(),
                route.getSource(),
                route.getDestination(),
                trip.getBus().getRegistrationNumber(),
                trip.getBus().getCategory().name(),
                trip.getDriver().getFullName(),
                trip.getStatus().name(),
                trip.getDepartureAt(),
                trip.getArrivalAt(),
                finalEstimatedArrival,
                tripDelayMinutes,
                latestLocationOpt.map(BusLocation::getLatitude).orElse(null),
                latestLocationOpt.map(BusLocation::getLongitude).orElse(null),
                latestLocationOpt.map(BusLocation::getSpeedKmh).orElse(null),
                lastPassedOrder,
                latestLocationOpt.map(BusLocation::getRecordedAt).orElse(null),
                progressList
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusLocation> getLocationHistory(Long tripId) {
        return busLocationRepository.findByTripIdOrderByRecordedAtAsc(tripId);
    }

    private void evaluateDelayAndNotify(Trip trip, Integer lastStopOrder, LocalDateTime now) {
        if (lastStopOrder == null) {
            return;
        }

        Optional<BusStop> stopOpt = trip.getRoute().getStops().stream()
                .filter(s -> s.getStopOrder() == lastStopOrder)
                .findFirst();

        if (stopOpt.isEmpty()) {
            return;
        }

        BusStop stop = stopOpt.get();
        LocalDateTime scheduledArrivalAtStop = trip.getDepartureAt().plusMinutes(stop.getMinutesFromDeparture());

        if (now.isAfter(scheduledArrivalAtStop)) {
            long delayMinutes = Duration.between(scheduledArrivalAtStop, now).toMinutes();
            int threshold = appProperties.tracking().delayThresholdMinutes();

            if (delayMinutes >= threshold) {
                // If trip status can transition to DELAYED, update it
                if (trip.getStatus() == TripStatus.SCHEDULED || trip.getStatus() == TripStatus.BOARDING) {
                    trip.changeStatus(TripStatus.DELAYED);
                }

                // Check and dispatch delay notification once
                if (!trip.isDelayNotified()) {
                    trip.setDelayNotified(true);
                    tripRepository.save(trip);

                    log.warn("Trip {} delayed by {} minutes (threshold: {}). Publishing TripDelayedEvent",
                            trip.getId(), delayMinutes, threshold);

                    eventPublisher.publishEvent(new TripDelayedEvent(
                            trip.getId(),
                            trip.getRoute().getCode(),
                            trip.getRoute().getSource() + " - " + trip.getRoute().getDestination(),
                            (int) delayMinutes,
                            trip.getArrivalAt().plusMinutes(delayMinutes),
                            now
                    ));
                }
            }
        }
    }
}
