package com.transitflow.service.transport;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.exception.*;
import com.transitflow.repository.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class AssignmentValidatorTest {

    @Mock
    private TripRepository tripRepository;

    private AssignmentValidator validator;
    private Bus bus;
    private Driver driver;
    private Route route;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties("Asia/Kolkata", null, null, null, null, null);
        validator = new DefaultAssignmentValidator(tripRepository, properties);

        bus = new Bus("KA-01-F-1111", BusCategory.AC, 40, 4, "WiFi");
        driver = new Driver("Ramesh", "ramesh@transitflow.dev", "hash", "9876543210", "DL-12345", LocalDate.now().plusYears(2));
        route = new Route("RT-1", "Source", "Dest", new BigDecimal("100.00"), 120);
    }

    @Test
    @DisplayName("Non-operational bus throws BusNotOperationalException")
    void nonOperationalBus_throwsException() {
        bus.markUnderMaintenance();
        LocalDate date = LocalDate.now();
        LocalDateTime dep = LocalDateTime.of(date, java.time.LocalTime.of(8, 0));
        LocalDateTime arr = dep.plusMinutes(120);

        assertThatThrownBy(() -> validator.validateBusNoOverlap(bus, dep, arr, List.of(), null, 30))
                .isInstanceOf(BusNotOperationalException.class)
                .hasMessageContaining("not operational");
    }

    @Test
    @DisplayName("Unavailable driver throws DriverUnavailableException")
    void unavailableDriver_throwsException() {
        driver.updateAvailability(DriverAvailability.ON_LEAVE);
        LocalDateTime dep = LocalDateTime.now().plusDays(1);
        LocalDateTime arr = dep.plusMinutes(120);

        assertThatThrownBy(() -> validator.validateDriverNoOverlap(driver, dep, arr, List.of(), null, 30))
                .isInstanceOf(DriverUnavailableException.class)
                .hasMessageContaining("ON_LEAVE");
    }

    @Test
    @DisplayName("Expired driver licence throws DriverLicenseExpiredException")
    void expiredLicence_throwsException() {
        Driver expiredDriver = new Driver("Old Driver", "old@transitflow.dev", "hash", "9876543210", "DL-OLD",
                LocalDate.now().minusDays(1));
        LocalDateTime dep = LocalDateTime.now().plusDays(1);
        LocalDateTime arr = dep.plusMinutes(120);

        assertThatThrownBy(() -> validator.validateDriverNoOverlap(expiredDriver, dep, arr, List.of(), null, 30))
                .isInstanceOf(DriverLicenseExpiredException.class)
                .hasMessageContaining("licence expired");
    }

    @Test
    @DisplayName("Overlap within turnaround buffer window throws BusScheduleConflictException")
    void busOverlap_withinTurnaroundBuffer_throwsConflict() {
        LocalDate date = LocalDate.now().plusDays(2);
        // Trip 1: 08:00 - 10:00 (with 30m buffer active until 10:30)
        LocalDateTime t1Dep = LocalDateTime.of(date, java.time.LocalTime.of(8, 0));
        LocalDateTime t1Arr = LocalDateTime.of(date, java.time.LocalTime.of(10, 0));
        Trip existingTrip = new Trip(null, route, bus, driver, date, t1Dep, t1Arr);

        // Candidate Trip 2: starts at 10:15 (before 10:30 buffer ends)
        LocalDateTime t2Dep = LocalDateTime.of(date, java.time.LocalTime.of(10, 15));
        LocalDateTime t2Arr = LocalDateTime.of(date, java.time.LocalTime.of(12, 15));

        assertThatThrownBy(() -> validator.validateBusNoOverlap(bus, t2Dep, t2Arr, List.of(existingTrip), null, 30))
                .isInstanceOf(BusScheduleConflictException.class)
                .hasMessageContaining("conflicts with trip");
    }

    @Test
    @DisplayName("Touching intervals exactly at turnaround buffer boundary are permitted")
    void busTouchingIntervals_atBufferBoundary_isPermitted() {
        LocalDate date = LocalDate.now().plusDays(2);
        // Trip 1: 08:00 - 10:00 (30m buffer ends exactly at 10:30)
        LocalDateTime t1Dep = LocalDateTime.of(date, java.time.LocalTime.of(8, 0));
        LocalDateTime t1Arr = LocalDateTime.of(date, java.time.LocalTime.of(10, 0));
        Trip existingTrip = new Trip(null, route, bus, driver, date, t1Dep, t1Arr);

        // Candidate Trip 2: starts at exactly 10:30
        LocalDateTime t2Dep = LocalDateTime.of(date, java.time.LocalTime.of(10, 30));
        LocalDateTime t2Arr = LocalDateTime.of(date, java.time.LocalTime.of(12, 30));

        assertThatCode(() -> validator.validateBusNoOverlap(bus, t2Dep, t2Arr, List.of(existingTrip), null, 30))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Cancelled trip is ignored during overlap validation")
    void cancelledTrip_isIgnored() {
        LocalDate date = LocalDate.now().plusDays(2);
        LocalDateTime t1Dep = LocalDateTime.of(date, java.time.LocalTime.of(8, 0));
        LocalDateTime t1Arr = LocalDateTime.of(date, java.time.LocalTime.of(10, 0));
        Trip cancelledTrip = new Trip(null, route, bus, driver, date, t1Dep, t1Arr);
        cancelledTrip.changeStatus(TripStatus.CANCELLED);

        // Candidate trip overlaps exactly with the cancelled trip window
        LocalDateTime t2Dep = LocalDateTime.of(date, java.time.LocalTime.of(8, 30));
        LocalDateTime t2Arr = LocalDateTime.of(date, java.time.LocalTime.of(10, 30));

        assertThatCode(() -> validator.validateBusNoOverlap(bus, t2Dep, t2Arr, List.of(cancelledTrip), null, 30))
                .doesNotThrowAnyException();
    }
}
