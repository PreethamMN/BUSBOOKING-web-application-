package com.transitflow.domain.enums;

public enum PaymentMethod {
    SIMULATED("Simulated Payment Gateway"),
    CARD("Credit / Debit Card"),
    UPI("UPI / QR Code"),
    NET_BANKING("Net Banking");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
