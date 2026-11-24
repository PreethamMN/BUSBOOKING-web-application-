package com.transitflow.domain;

import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.exception.InvalidTripStatusTransitionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TripStatusTransitionTest {

    static Stream<Arguments> allStatusPairs() {
        List<Arguments> pairs = new ArrayList<>();
        for (TripStatus current : TripStatus.values()) {
            for (TripStatus target : TripStatus.values()) {
                boolean expectedAllowed = current.allowedNextStatuses().contains(target);
                pairs.add(Arguments.of(current, target, expectedAllowed));
            }
        }
        return pairs.stream();
    }

    @ParameterizedTest(name = "{0} -> {1} should be allowed={2}")
    @MethodSource("allStatusPairs")
    @DisplayName("Verify every pairwise TripStatus state transition per PRD §9.4")
    void verifyStatusTransition(TripStatus current, TripStatus target, boolean expectedAllowed) {
        assertThat(current.canTransitionTo(target))
                .as("Transition from %s to %s", current, target)
                .isEqualTo(expectedAllowed);
    }

    @Test
    @DisplayName("Trip.changeStatus throws InvalidTripStatusTransitionException on illegal transition")
    void tripChangeStatus_illegalTransition_throwsException() {
        Route route = new Route("RT-100", "City A", "City B", new BigDecimal("100.00"), 120);
        Bus bus = new Bus("KA-01-F-1111", com.transitflow.domain.enums.BusCategory.AC, 40, 4, null);
        Driver driver = new Driver("John Doe", "john@transitflow.dev", "hash", "9876543210", "DL-111", LocalDate.now().plusYears(1));
        LocalDate date = LocalDate.now();
        LocalDateTime dep = LocalDateTime.of(date, java.time.LocalTime.of(8, 0));
        LocalDateTime arr = dep.plusMinutes(120);

        Trip trip = new Trip(null, route, bus, driver, date, dep, arr);
        assertThat(trip.getStatus()).isEqualTo(TripStatus.SCHEDULED);

        // SCHEDULED -> COMPLETED is invalid (must go via BOARDING -> DEPARTED -> COMPLETED)
        assertThatThrownBy(() -> trip.changeStatus(TripStatus.COMPLETED))
                .isInstanceOf(InvalidTripStatusTransitionException.class)
                .hasMessageContaining("Cannot transition trip status from SCHEDULED to COMPLETED");

        // SCHEDULED -> BOARDING is valid
        trip.changeStatus(TripStatus.BOARDING);
        assertThat(trip.getStatus()).isEqualTo(TripStatus.BOARDING);

        // BOARDING -> DEPARTED is valid
        trip.changeStatus(TripStatus.DEPARTED);
        assertThat(trip.getStatus()).isEqualTo(TripStatus.DEPARTED);

        // DEPARTED -> COMPLETED is valid
        trip.changeStatus(TripStatus.COMPLETED);
        assertThat(trip.getStatus()).isEqualTo(TripStatus.COMPLETED);

        // COMPLETED -> any other status is invalid (terminal state)
        assertThatThrownBy(() -> trip.changeStatus(TripStatus.SCHEDULED))
                .isInstanceOf(InvalidTripStatusTransitionException.class);
    }
}
