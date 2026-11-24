package com.transitflow.exception;

public class CancellationNotAllowedException extends BusinessRuleException {
    public CancellationNotAllowedException(String message) {
        super(message);
    }
}
