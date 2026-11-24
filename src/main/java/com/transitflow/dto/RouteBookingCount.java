package com.transitflow.dto;

public record RouteBookingCount(
        String routeCode,
        String routeName,
        long bookingCount
) {
}
