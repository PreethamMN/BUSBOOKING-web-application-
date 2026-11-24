package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;
import java.util.List;

public record FareBreakdown(
        List<FareComponent> components,
        BigDecimal perSeat,
        int seats,
        BigDecimal total
) {
    public FareBreakdown {
        perSeat = Money.of(perSeat);
        total = Money.of(total);
    }
}
