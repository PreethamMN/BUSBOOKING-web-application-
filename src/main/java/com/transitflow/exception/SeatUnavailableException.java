package com.transitflow.exception;

public class SeatUnavailableException extends ConflictException {
    public SeatUnavailableException(String message) {
        super(message);
    }
}
