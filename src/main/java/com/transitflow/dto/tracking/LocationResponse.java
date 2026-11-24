package com.transitflow.dto.tracking;

import java.time.LocalDateTime;

public record LocationResponse(
        Long id,
        Long tripId,
        double latitude,
        double longitude,
        Double speedKmh,
        Integer lastStopOrder,
        LocalDateTime recordedAt
) {
}
