package com.transitflow;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.PaymentMethod;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.enums.SeatStatus;
import com.transitflow.domain.model.*;
import com.transitflow.dto.PaymentForm;
import com.transitflow.repository.*;
import com.transitflow.service.booking.BookingService;
import com.transitflow.service.booking.SeatService;
import com.transitflow.util.CsvWriter;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Regression & Improvement Verification Tests")
class ImprovementRegressionTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private BusRepository busRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private PassengerRepository passengerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private TripSeatRepository tripSeatRepository;

    @Autowired
    private SeatService seatService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Route savedRoute;
    private Bus savedBus;
    private Driver savedDriver;
    private Passenger savedPassenger;
    private Trip savedTrip;

    @BeforeEach
    void setUp() {
        if (!userRepository.existsByEmail("super.reg@transitflow.dev")) {
            userRepository.save(new Admin("Super Reg", "super.reg@transitflow.dev",
                    passwordEncoder.encode("Secret@123"), Role.SUPER_ADMIN));
        }

        savedPassenger = passengerRepository.findByEmail("pass.reg@transitflow.dev")
                .orElseGet(() -> passengerRepository.save(new Passenger(
                        "Reg Passenger", "pass.reg@transitflow.dev", passwordEncoder.encode("Secret@123"),
                        "PSG-REG-01", "9876500001")));

        savedDriver = driverRepository.findByLicenceNumber("DL-REG-001")
                .orElseGet(() -> driverRepository.save(new Driver(
                        "Reg Driver", "driver.reg@transitflow.dev", passwordEncoder.encode("Secret@123"),
                        "9876500002", "DL-REG-001", LocalDate.now().plusYears(3))));

        savedBus = busRepository.findByRegistrationNumber("KA-01-REG-100")
                .orElseGet(() -> busRepository.save(new Bus(
                        "KA-01-REG-100", BusCategory.AC, 20, 4, "WiFi, AC")));

        savedRoute = routeRepository.findByCode("RT-REG-01")
                .orElseGet(() -> {
                    Route r = new Route("RT-REG-01", "Bengaluru", "Hassan", new BigDecimal("185.00"), 210);
                    r.addStop(new BusStop("Bengaluru", 1, BigDecimal.ZERO, 0, 12.97, 77.59));
                    r.addStop(new BusStop("Hassan", 2, new BigDecimal("185.00"), 210, 13.00, 76.10));
                    return routeRepository.save(r);
                });

        LocalDate date = LocalDate.now().plusDays(6);
        savedTrip = tripRepository.findByTripDateAndRouteId(date, savedRoute.getId())
                .stream().findFirst()
                .orElseGet(() -> {
                    Trip t = tripRepository.save(new Trip(null, savedRoute, savedBus, savedDriver, date,
                            date.atTime(9, 0), date.atTime(12, 30)));
                    tripSeatRepository.save(new TripSeat(t, "1A"));
                    tripSeatRepository.save(new TripSeat(t, "1B"));
                    return t;
                });
    }

    @Test
    @DisplayName("Public /api/routes and /actuator/health succeed without LazyInitializationException")
    void apiRoutesAndHealthWorkWithOpenInViewFalse() throws Exception {
        mockMvc.perform(get("/api/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "super.reg@transitflow.dev", roles = {"SUPER_ADMIN"})
    @DisplayName("Authenticated /api/buses returns DTO list without LazyInitializationException")
    void apiBusesReturnsDtoList() throws Exception {
        mockMvc.perform(get("/api/buses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "super.reg@transitflow.dev", roles = {"SUPER_ADMIN"})
    @DisplayName("Admin route detail, bus detail, paginated audit logs, and paginated bookings render cleanly")
    void adminViewsRenderWithoutLazyErrorsAndSupportPagination() throws Exception {
        mockMvc.perform(get("/admin/routes/" + savedRoute.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/routes/detail"));

        mockMvc.perform(get("/admin/buses/" + savedBus.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/buses/detail"));

        mockMvc.perform(get("/admin/audit-logs").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("auditPage", "auditLogs"));

        mockMvc.perform(get("/admin/bookings").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("bookingPage", "bookings"));
    }

    @Test
    @WithMockUser(username = "driver.reg@transitflow.dev", roles = {"DRIVER"})
    @DisplayName("Driver can verify confirmed boarding pass for their assigned trip")
    void driverCanVerifyConfirmedBoardingPass() throws Exception {
        Booking held = seatService.holdSeats(savedTrip.getId(), List.of("1A"), savedPassenger);
        bookingService.pay(held.getReference(),
                new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString()),
                savedPassenger);

        mockMvc.perform(post("/driver/trips/" + savedTrip.getId() + "/verify")
                        .with(csrf())
                        .param("bookingReference", "TKT-" + held.getReference()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("TripSeat.releaseIfHeldBy only releases seat held by matching booking ID")
    void releaseIfHeldByGuardsNewerHold() {
        TripSeat seat = new TripSeat(savedTrip, "2A");
        seat.hold(200L, LocalDateTime.now().plusMinutes(10));

        // Attempted release by expired booking 100L must NOT clear hold owned by 200L
        assertThat(seat.releaseIfHeldBy(100L)).isFalse();
        assertThat(seat.getStatus()).isEqualTo(SeatStatus.HELD);
        assertThat(seat.getBookingId()).isEqualTo(200L);

        // Release by owning booking 200L succeeds
        assertThat(seat.releaseIfHeldBy(200L)).isTrue();
        assertThat(seat.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(seat.getBookingId()).isNull();
    }

    @Test
    @DisplayName("CsvWriter neutralizes formula injection while preserving negative numbers")
    void csvWriterNeutralizesFormulaInjection() {
        assertThat(CsvWriter.escapeValue("=CMD()")).startsWith("\t=");
        assertThat(CsvWriter.escapeValue("+1+1")).startsWith("\t+");
        assertThat(CsvWriter.escapeValue("-1+1")).startsWith("\t-");
        assertThat(CsvWriter.escapeValue("@SUM(A1)")).startsWith("\t@");
        assertThat(CsvWriter.escapeValue("-42.50")).isEqualTo("-42.50");
    }

    @Test
    @DisplayName("JPA entities implement consistent equals and hashCode")
    void entitiesImplementEqualsAndHashCode() {
        Bus unsaved1 = new Bus("KA-99-0001", BusCategory.AC, 40, 4, "WiFi");
        Bus unsaved2 = new Bus("KA-99-0002", BusCategory.AC, 40, 4, "WiFi");
        assertThat(unsaved1).isEqualTo(unsaved1);
        assertThat(unsaved1).isNotEqualTo(unsaved2);

        Bus reloaded = busRepository.findById(savedBus.getId()).orElseThrow();
        assertThat(reloaded).isEqualTo(savedBus);
        assertThat(reloaded.hashCode()).isEqualTo(savedBus.hashCode());
    }

    @Test
    @DisplayName("Trip and route search support city aliases and intermediate stops")
    void tripAndRouteSearchSupportAliasesAndStops() throws Exception {
        LocalDate futureDate = savedTrip.getTripDate();

        // RT-REG-01 runs Bengaluru -> Hassan; searching "Bangalore" -> "Hassan" must match
        mockMvc.perform(get("/api/trips/search")
                        .param("source", "Bangalore")
                        .param("destination", "Hassan")
                        .param("date", futureDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].routeCode").value("RT-REG-01"));

        // Reverse direction must NOT match the forward-only route
        mockMvc.perform(get("/api/trips/search")
                        .param("source", "Hassan")
                        .param("destination", "Bangalore")
                        .param("date", futureDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/routes")
                        .param("source", "Bangalore")
                        .param("destination", "Hassan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("RT-REG-01"));

        mockMvc.perform(get("/search")
                        .param("source", "Bangalore")
                        .param("destination", "Hassan")
                        .param("date", futureDate.toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("searched", true));
    }
}
