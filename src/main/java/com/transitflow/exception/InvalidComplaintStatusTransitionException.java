package com.transitflow.exception;

import com.transitflow.domain.enums.ComplaintStatus;

public class InvalidComplaintStatusTransitionException extends BusinessRuleException {

    public InvalidComplaintStatusTransitionException(String message) {
        super(message);
    }

    public InvalidComplaintStatusTransitionException(ComplaintStatus current, ComplaintStatus target) {
        super("Cannot transition complaint status from " + current + " to " + target);
    }
}
