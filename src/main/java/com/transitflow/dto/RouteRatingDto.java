package com.transitflow.dto;

/**
 * Route average rating projection DTO.
 */
public record RouteRatingDto(
        Long routeId,
        String routeCode,
        Double averageRating,
        Long reviewCount
) {
}
