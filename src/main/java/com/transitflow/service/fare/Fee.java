package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;

public record Fee(String description, BigDecimal amount) implements FareComponent {
    public Fee {
        amount = Money.of(amount);
    }
}
