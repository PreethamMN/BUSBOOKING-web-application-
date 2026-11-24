package com.transitflow.dto;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.model.Booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        Long id,
        String reference,
        Long tripId,
        String source,
        String destination,
        LocalDateTime departureAt,
        List<String> seats,
        BigDecimal totalAmount,
        BookingStatus status,
        LocalDateTime holdExpiresAt,
        LocalDateTime createdAt
) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(),
                b.getReference(),
                b.getTrip() != null ? b.getTrip().getId() : null,
                b.getTrip() != null && b.getTrip().getRoute() != null ? b.getTrip().getRoute().getSource() : null,
                b.getTrip() != null && b.getTrip().getRoute() != null ? b.getTrip().getRoute().getDestination() : null,
                b.getTrip() != null ? b.getTrip().getDepartureAt() : null,
                b.getBookingSeats() != null ? b.getBookingSeats().stream().map(s -> s.getSeatNumber()).toList() : List.of(),
                b.getTotalAmount(),
                b.getStatus(),
                b.getHoldExpiresAt(),
                b.getCreatedAt()
        );
    }
}
