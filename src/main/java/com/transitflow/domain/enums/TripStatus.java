package com.transitflow.domain.enums;

import java.util.Collections;
import java.util.Set;

/**
 * State machine for Trip lifecycle per PRD §9.4 and §13.3.
 * Enforces valid state transitions across drivers and the scheduling engine.
 */
public enum TripStatus {

    SCHEDULED {
        @Override
        public Set<TripStatus> allowedNextStatuses() {
            return Set.of(BOARDING, DELAYED, CANCELLED);
        }
    },
    DELAYED {
        @Override
        public Set<TripStatus> allowedNextStatuses() {
            return Set.of(BOARDING, CANCELLED);
        }
    },
    BOARDING {
        @Override
        public Set<TripStatus> allowedNextStatuses() {
            return Set.of(DEPARTED, CANCELLED);
        }
    },
    DEPARTED {
        @Override
        public Set<TripStatus> allowedNextStatuses() {
            return Set.of(COMPLETED);
        }
    },
    COMPLETED {
        @Override
        public Set<TripStatus> allowedNextStatuses() {
            return Collections.emptySet();
        }
    },
    CANCELLED {
        @Override
        public Set<TripStatus> allowedNextStatuses() {
            return Collections.emptySet();
        }
    };

    public abstract Set<TripStatus> allowedNextStatuses();

    public boolean canTransitionTo(TripStatus next) {
        return next != null && allowedNextStatuses().contains(next);
    }
}
