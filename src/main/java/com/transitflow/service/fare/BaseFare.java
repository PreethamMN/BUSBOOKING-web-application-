package com.transitflow.service.fare;

import com.transitflow.util.Money;

import java.math.BigDecimal;

public record BaseFare(String description, BigDecimal amount) implements FareComponent {
    public BaseFare {
        amount = Money.of(amount);
    }
}
