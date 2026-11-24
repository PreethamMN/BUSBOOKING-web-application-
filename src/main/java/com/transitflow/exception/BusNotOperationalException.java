package com.transitflow.exception;

public class BusNotOperationalException extends BusinessRuleException {
    public BusNotOperationalException(String message) {
        super(message);
    }
}
