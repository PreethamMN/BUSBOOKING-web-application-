package com.transitflow.dto;

/**
 * Bus average rating projection DTO.
 */
public record BusRatingDto(
        Long busId,
        String registrationNumber,
        Double averageRating,
        Long reviewCount
) {
}
