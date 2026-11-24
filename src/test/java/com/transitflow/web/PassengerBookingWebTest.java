package com.transitflow.web;

import com.transitflow.domain.enums.*;
import com.transitflow.domain.model.*;
import com.transitflow.repository.*;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PassengerBookingWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PassengerRepository passengerRepository;

    @Autowired
    private BusRepository busRepository;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private TripSeatRepository tripSeatRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long testTripId;

    @BeforeEach
    void setupTestData() {
        passengerRepository.findByEmail("pass.web@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Web Passenger", "pass.web@example.com", passwordEncoder.encode("Password@123"), "PC-WEB-001", "+919871112233")));

        Route route = routeRepository.findByCode("BLR-MYS-WEB")
                .orElseGet(() -> routeRepository.save(new Route("BLR-MYS-WEB", "Bangalore", "Mysore", new BigDecimal("145.00"), 180)));

        Bus bus = busRepository.findByRegistrationNumber("KA-01-WEB-55")
                .orElseGet(() -> busRepository.save(new Bus("KA-01-WEB-55", BusCategory.AC, 40, 4, "AC, WiFi")));

        Driver driver = driverRepository.findByLicenceNumber("DL-WEB-001")
                .orElseGet(() -> driverRepository.save(new Driver("Driver Web", "driver.web@example.com", passwordEncoder.encode("Password@123"), "+919871112244",
                        "DL-WEB-001", LocalDate.now().plusYears(2))));

        LocalDate journeyDate = LocalDate.now().plusDays(4);
        Trip trip = tripRepository.save(new Trip(null, route, bus, driver, journeyDate,
                journeyDate.atTime(10, 0),
                journeyDate.atTime(13, 30)));
        testTripId = trip.getId();

        tripSeatRepository.save(new TripSeat(trip, "1A"));
        tripSeatRepository.save(new TripSeat(trip, "1B"));
    }

    @Test
    @DisplayName("Anonymous user accessing passenger bookings is redirected to /login")
    void anonymousCannotAccessBookings() throws Exception {
        mockMvc.perform(get("/passenger/bookings").header("Accept", "text/html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "driver.web@example.com", roles = {"DRIVER"})
    @DisplayName("Driver role cannot access /passenger/bookings (403 Forbidden)")
    void driverCannotAccessPassengerBookings() throws Exception {
        mockMvc.perform(get("/passenger/bookings"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "pass.web@example.com", roles = {"PASSENGER"})
    @DisplayName("Authenticated passenger can access /passenger/bookings")
    void passengerCanAccessMyBookings() throws Exception {
        mockMvc.perform(get("/passenger/bookings"))
                .andExpect(status().isOk())
                .andExpect(view().name("passenger/bookings"))
                .andExpect(model().attributeExists("upcomingBookings", "pastBookings", "allBookings"));
    }

    @Test
    @WithMockUser(username = "pass.web@example.com", roles = {"PASSENGER"})
    @DisplayName("Passenger holding seats successfully redirects to checkout page")
    void passengerCanHoldSeats() throws Exception {
        mockMvc.perform(post("/passenger/bookings/hold")
                        .with(csrf())
                        .param("tripId", testTripId.toString())
                        .param("seatNumbers", "1A"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/passenger/bookings/*/checkout"));
    }
}
