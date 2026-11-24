package com.transitflow.dto;

import java.util.List;

/**
 * Summary record capturing aggregated feedback statistics across routes and buses.
 */
public record FeedbackSummary(
        List<RouteRatingDto> routeRatings,
        List<BusRatingDto> busRatings
) {
}
