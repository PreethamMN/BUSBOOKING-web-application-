package com.transitflow.service.fare;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.FareRule;

import java.math.BigDecimal;

public record FareContext(
        BigDecimal distanceKm,
        BusCategory category,
        int seats,
        FareRule rule
) {
}
