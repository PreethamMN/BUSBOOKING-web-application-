package com.transitflow.dto;

import com.transitflow.domain.enums.SeatStatus;

public record SeatView(
        String seatNumber,
        SeatStatus status,
        boolean available,
        boolean aisleGapAfter
) {
}
