package com.transitflow.web;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.TripStatus;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DriverPortalSecurityTest {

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

    private Long tripOfDriverBId;

    @BeforeEach
    void setupTestData() {
        Driver driverA = driverRepository.findByLicenceNumber("DL-A-101")
                .orElseGet(() -> driverRepository.save(new Driver(
                        "Driver Alpha", "driverA@transitflow.dev", passwordEncoder.encode("SecretPass@1"),
                        "9876543211", "DL-A-101", LocalDate.now().plusYears(2))));

        Driver driverB = driverRepository.findByLicenceNumber("DL-B-202")
                .orElseGet(() -> driverRepository.save(new Driver(
                        "Driver Beta", "driverB@transitflow.dev", passwordEncoder.encode("SecretPass@2"),
                        "9876543222", "DL-B-202", LocalDate.now().plusYears(2))));

        Bus bus = busRepository.findByRegistrationNumber("KA-01-SEC-3333")
                .orElseGet(() -> busRepository.save(new Bus(
                        "KA-01-SEC-3333", BusCategory.AC, 40, 4, "WiFi")));

        Route route = routeRepository.findByCode("RT-SEC-01")
                .orElseGet(() -> routeRepository.save(new Route(
                        "RT-SEC-01", "City A", "City B", new BigDecimal("100.00"), 120)));

        LocalDate date = LocalDate.now().plusDays(5);
        Trip trip = new Trip(null, route, bus, driverB, date,
                LocalDateTime.of(date, java.time.LocalTime.of(8, 0)),
                LocalDateTime.of(date, java.time.LocalTime.of(10, 0)));
        Trip savedTrip = tripRepository.save(trip);
        tripOfDriverBId = savedTrip.getId();
    }

    @Test
    @WithMockUser(username = "passenger1@transitflow.dev", roles = {"PASSENGER"})
    @DisplayName("Passenger cannot access driver portal (403 Forbidden)")
    void passengerCannotAccessDriverPortal() throws Exception {
        mockMvc.perform(get("/driver/trips"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "driverA@transitflow.dev", roles = {"DRIVER"})
    @DisplayName("Driver A cannot view detail of trip assigned to Driver B (403 Forbidden)")
    void driverCannotViewAnotherDriversTrip() throws Exception {
        mockMvc.perform(get("/driver/trips/" + tripOfDriverBId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "driverB@transitflow.dev", roles = {"DRIVER"})
    @DisplayName("Driver B can view their own assigned trip detail (200 OK)")
    void driverCanViewOwnTrip() throws Exception {
        mockMvc.perform(get("/driver/trips/" + tripOfDriverBId))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "driverA@transitflow.dev", roles = {"DRIVER"})
    @DisplayName("Driver A cannot advance status of trip assigned to Driver B (403 Forbidden)")
    void driverCannotAdvanceAnotherDriversTripStatus() throws Exception {
        mockMvc.perform(post("/driver/trips/" + tripOfDriverBId + "/status")
                        .with(csrf())
                        .param("status", "BOARDING"))
                .andExpect(status().isForbidden());
    }
}
