package com.transitflow.api;

import com.transitflow.domain.model.BusLocation;
import com.transitflow.dto.tracking.LocationResponse;
import com.transitflow.dto.tracking.RecordLocationRequest;
import com.transitflow.dto.tracking.TripTrackingDto;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.tracking.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

/**
 * REST API controller handling real-time telemetry ingestion and trip tracking lookups per PRD §6.11 and §8.4.
 */
@RestController
@RequestMapping("/api/tracking")
public class TrackingApiController {

    private final TrackingService trackingService;
    private final CurrentUserService currentUserService;

    public TrackingApiController(TrackingService trackingService, CurrentUserService currentUserService) {
        this.trackingService = Objects.requireNonNull(trackingService, "TrackingService cannot be null");
        this.currentUserService = Objects.requireNonNull(currentUserService, "CurrentUserService cannot be null");
    }

    @PostMapping("/location")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<LocationResponse> recordLocation(@Valid @RequestBody RecordLocationRequest request) {
        Long driverUserId = currentUserService.getRequiredCurrentUserId();
        BusLocation saved = trackingService.recordLocation(
                request.tripId(),
                request.latitude(),
                request.longitude(),
                request.speedKmh(),
                request.lastStopOrder(),
                driverUserId
        );

        LocationResponse response = new LocationResponse(
                saved.getId(),
                saved.getTrip().getId(),
                saved.getLatitude(),
                saved.getLongitude(),
                saved.getSpeedKmh(),
                saved.getLastStopOrder(),
                saved.getRecordedAt()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/trips/{tripId}")
    public ResponseEntity<TripTrackingDto> getTripTracking(@PathVariable("tripId") Long tripId) {
        TripTrackingDto tracking = trackingService.getTripTracking(tripId);
        return ResponseEntity.ok(tracking);
    }
}
