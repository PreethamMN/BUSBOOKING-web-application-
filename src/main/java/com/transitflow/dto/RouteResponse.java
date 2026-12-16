package com.transitflow.dto;

import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Route;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Clean API projection DTO for bus route endpoints avoiding circular JPA serialization.
 */
public record RouteResponse(
        Long id,
        String code,
        String source,
        String destination,
        BigDecimal distanceKm,
        int estDurationMinutes,
        boolean active,
        List<StopDetail> stops
) {
    public record StopDetail(
            Long id,
            String stopName,
            int stopOrder,
            BigDecimal distanceFromSourceKm,
            int minutesFromDeparture,
            Double latitude,
            Double longitude
    ) {
        public static StopDetail fromEntity(BusStop stop) {
            return new StopDetail(
                    stop.getId(),
                    stop.getStopName(),
                    stop.getStopOrder(),
                    stop.getDistanceFromSourceKm(),
                    stop.getMinutesFromDeparture(),
                    stop.getLatitude(),
                    stop.getLongitude()
            );
        }
    }

    public static RouteResponse fromEntity(Route route) {
        List<StopDetail> stopList = route.getStops() != null
                ? route.getStops().stream().map(StopDetail::fromEntity).toList()
                : Collections.emptyList();

        return new RouteResponse(
                route.getId(),
                route.getCode(),
                route.getSource(),
                route.getDestination(),
                route.getDistanceKm(),
                route.getEstDurationMinutes(),
                route.isActive(),
                stopList
        );
    }
}
