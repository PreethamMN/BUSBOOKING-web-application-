package com.transitflow.service.tracking;

import com.transitflow.domain.model.BusLocation;
import com.transitflow.dto.tracking.TripTrackingDto;

import java.util.List;

/**
 * Service orchestrating telemetry ingestion, trajectory interpolation, ETA prediction,
 * and operational delay alerting per PRD §6.11 and §6.12.
 */
public interface TrackingService {

    BusLocation recordLocation(Long tripId, double latitude, double longitude, Double speedKmh, Integer lastStopOrder, Long driverUserId);

    TripTrackingDto getTripTracking(Long tripId);

    List<BusLocation> getLocationHistory(Long tripId);
}
