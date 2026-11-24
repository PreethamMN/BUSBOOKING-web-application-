package com.transitflow.exception;

public class BusScheduleConflictException extends ConflictException {
    public BusScheduleConflictException(String message) {
        super(message);
    }
}
