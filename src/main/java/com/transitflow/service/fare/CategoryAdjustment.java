package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;

public record CategoryAdjustment(String description, BigDecimal amount) implements FareComponent {
    public CategoryAdjustment {
        amount = Money.of(amount);
    }
}
