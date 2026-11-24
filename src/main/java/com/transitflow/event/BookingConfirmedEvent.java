package com.transitflow.event;

public record BookingConfirmedEvent(
        Long bookingId,
        String reference,
        Long passengerUserId
) {
}
