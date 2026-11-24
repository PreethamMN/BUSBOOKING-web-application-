package com.transitflow.domain.enums;

/**
 * Lifecycle state of a passenger complaint per PRD §6.14.
 */
public enum ComplaintStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    /**
     * Enforces valid complaint lifecycle state transitions.
     */
    public boolean canTransitionTo(ComplaintStatus next) {
        if (this == next) {
            return true;
        }
        return switch (this) {
            case OPEN -> next == IN_PROGRESS || next == RESOLVED || next == CLOSED;
            case IN_PROGRESS -> next == RESOLVED || next == CLOSED;
            case RESOLVED -> next == CLOSED || next == OPEN;
            case CLOSED -> next == OPEN;
        };
    }
}
