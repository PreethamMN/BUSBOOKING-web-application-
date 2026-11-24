package com.transitflow.api;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.repository.BusRepository;
import com.transitflow.repository.DriverRepository;
import com.transitflow.repository.RouteRepository;
import com.transitflow.repository.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("TrackingApiController Security and Endpoint Tests")
class TrackingApiControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private BusRepository busRepository;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long tripId;

    @BeforeEach
    void setupTestData() {
        Driver driver = driverRepository.findByLicenceNumber("DL-TRK-777")
                .orElseGet(() -> driverRepository.save(new Driver(
                        "Tracking Pilot", "pilot.tracking@transitflow.dev", passwordEncoder.encode("SecretPass@1"),
                        "9876543999", "DL-TRK-777", LocalDate.now().plusYears(2))));

        Bus bus = busRepository.findByRegistrationNumber("KA-01-TRK-8888")
                .orElseGet(() -> busRepository.save(new Bus(
                        "KA-01-TRK-8888", BusCategory.AC, 40, 4, "WiFi, GPS")));

        Route route = routeRepository.findByCode("RT-TRK-01")
                .orElseGet(() -> routeRepository.save(new Route(
                        "RT-TRK-01", "Hubli", "Dharwad", new BigDecimal("25.00"), 45)));

        LocalDate date = LocalDate.now().plusDays(2);
        Trip trip = new Trip(null, route, bus, driver, date,
                LocalDateTime.of(date, java.time.LocalTime.of(9, 0)),
                LocalDateTime.of(date, java.time.LocalTime.of(10, 0)));
        Trip saved = tripRepository.save(trip);
        tripId = saved.getId();
    }

    @Test
    @DisplayName("Unauthenticated request cannot post location (401 Unauthorized)")
    void anonymousCannotPostLocation() throws Exception {
        String json = """
                {
                    "tripId": %d,
                    "latitude": 15.3647,
                    "longitude": 75.1240,
                    "speedKmh": 45.0,
                    "lastStopOrder": 1
                }
                """.formatted(tripId);

        mockMvc.perform(post("/api/tracking/location")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "passenger1@transitflow.dev", roles = {"PASSENGER"})
    @DisplayName("Passenger role cannot post driver telemetry (403 Forbidden)")
    void passengerCannotPostLocation() throws Exception {
        String json = """
                {
                    "tripId": %d,
                    "latitude": 15.3647,
                    "longitude": 75.1240,
                    "speedKmh": 45.0,
                    "lastStopOrder": 1
                }
                """.formatted(tripId);

        mockMvc.perform(post("/api/tracking/location")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "pilot.tracking@transitflow.dev", roles = {"DRIVER"})
    @DisplayName("Assigned driver can post valid location telemetry (200 OK)")
    void assignedDriverCanPostLocation() throws Exception {
        String json = """
                {
                    "tripId": %d,
                    "latitude": 15.3647,
                    "longitude": 75.1240,
                    "speedKmh": 48.5,
                    "lastStopOrder": 1
                }
                """.formatted(tripId);

        mockMvc.perform(post("/api/tracking/location")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(tripId))
                .andExpect(jsonPath("$.latitude").value(15.3647))
                .andExpect(jsonPath("$.longitude").value(75.1240));
    }

    @Test
    @WithMockUser(username = "pilot.tracking@transitflow.dev", roles = {"DRIVER"})
    @DisplayName("Driver location post rejects out-of-range latitude (400 Bad Request)")
    void rejectsInvalidCoordinates() throws Exception {
        String json = """
                {
                    "tripId": %d,
                    "latitude": 150.0,
                    "longitude": 75.1240,
                    "speedKmh": 48.5,
                    "lastStopOrder": 1
                }
                """.formatted(tripId);

        mockMvc.perform(post("/api/tracking/location")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Public or authenticated users can retrieve trip tracking data")
    void canGetTripTracking() throws Exception {
        mockMvc.perform(get("/api/tracking/trips/" + tripId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(tripId))
                .andExpect(jsonPath("$.routeCode").value("RT-TRK-01"));
    }
}
