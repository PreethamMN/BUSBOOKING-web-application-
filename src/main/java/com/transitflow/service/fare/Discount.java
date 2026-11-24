package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;

public record Discount(String description, BigDecimal amount) implements FareComponent {
    public Discount {
        amount = Money.of(amount);
    }
}
