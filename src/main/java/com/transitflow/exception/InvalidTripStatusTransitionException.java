package com.transitflow.exception;

public class InvalidTripStatusTransitionException extends BusinessRuleException {
    public InvalidTripStatusTransitionException(String message) {
        super(message);
    }
}
