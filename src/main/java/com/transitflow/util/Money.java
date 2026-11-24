package com.transitflow.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Utility class enforcing project-wide currency calculation standards.
 * Enforces BigDecimal scale 2 and RoundingMode.HALF_UP per context.md §2 and PRD §9.
 */
public final class Money {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final BigDecimal ZERO = of(BigDecimal.ZERO);

    private Money() {}

    public static BigDecimal of(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        }
        return value.setScale(SCALE, ROUNDING);
    }

    public static BigDecimal of(double value) {
        return BigDecimal.valueOf(value).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal of(String value) {
        return new BigDecimal(value).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal multiply(BigDecimal amount, BigDecimal factor) {
        return of(amount).multiply(factor).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal multiply(BigDecimal amount, int factor) {
        return of(amount).multiply(BigDecimal.valueOf(factor)).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return of(a).add(of(b)).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return of(a).subtract(of(b)).setScale(SCALE, ROUNDING);
    }
}
