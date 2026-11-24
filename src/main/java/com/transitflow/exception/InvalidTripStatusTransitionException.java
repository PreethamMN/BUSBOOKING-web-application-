package com.transitflow.exception;

import com.transitflow.domain.enums.TripStatus;

public class InvalidTripStatusTransitionException extends BusinessRuleException {

    public InvalidTripStatusTransitionException(String message) {
        super(message);
    }

    public InvalidTripStatusTransitionException(TripStatus current, TripStatus target) {
        super("Cannot transition trip status from " + current + " to " + target);
    }
}
