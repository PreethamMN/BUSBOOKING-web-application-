package com.transitflow.exception;

public class DriverLicenseExpiredException extends BusinessRuleException {
    public DriverLicenseExpiredException(String message) {
        super(message);
    }
}
