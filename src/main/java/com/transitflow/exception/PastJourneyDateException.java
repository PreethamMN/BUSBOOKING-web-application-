package com.transitflow.exception;

public class PastJourneyDateException extends ValidationException {
    public PastJourneyDateException(String message) {
        super(message);
    }
}
