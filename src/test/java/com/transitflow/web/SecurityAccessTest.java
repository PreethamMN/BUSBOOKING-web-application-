package com.transitflow.web;

import com.transitflow.domain.enums.DriverAvailability;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Admin;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Passenger;
import com.transitflow.repository.UserRepository;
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

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setupTestData() {
        if (!userRepository.existsByEmail("test.passenger@transitflow.dev")) {
            Passenger p = new Passenger("Test Passenger", "test.passenger@transitflow.dev",
                    passwordEncoder.encode("SecretPass@123"), "PSG-009901", "9876543210");
            userRepository.save(p);
        }

        if (!userRepository.existsByEmail("test.driver@transitflow.dev")) {
            Driver d = new Driver("Test Driver", "test.driver@transitflow.dev",
                    passwordEncoder.encode("SecretPass@123"), "9876543211", "DL-99-2024-001",
                    LocalDate.now().plusYears(2));
            userRepository.save(d);
        }

        if (!userRepository.existsByEmail("test.admin@transitflow.dev")) {
            Admin a = new Admin("Test Admin", "test.admin@transitflow.dev",
                    passwordEncoder.encode("SecretPass@123"), Role.TRANSPORT_ADMIN);
            userRepository.save(a);
        }

        if (!userRepository.existsByEmail("deactivated@transitflow.dev")) {
            Passenger deact = new Passenger("Deactivated User", "deactivated@transitflow.dev",
                    passwordEncoder.encode("SecretPass@123"), "PSG-009999", "9876543299");
            deact.deactivate();
            userRepository.save(deact);
        }
    }

    @Test
    @WithMockUser(username = "test.passenger@transitflow.dev", roles = {"PASSENGER"})
    @DisplayName("Passenger role gets 403 on admin dashboard")
    void passengerCannotAccessAdminDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "test.passenger@transitflow.dev", roles = {"PASSENGER"})
    @DisplayName("Passenger role gets 403 on driver dashboard")
    void passengerCannotAccessDriverDashboard() throws Exception {
        mockMvc.perform(get("/driver/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "test.driver@transitflow.dev", roles = {"DRIVER"})
    @DisplayName("Driver role gets 403 on admin dashboard")
    void driverCannotAccessAdminDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Login as passenger redirects to /passenger/dashboard")
    void loginAsPassengerRedirectsToPassengerDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "test.passenger@transitflow.dev")
                        .param("password", "SecretPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/passenger/dashboard"));
    }

    @Test
    @DisplayName("Login as driver redirects to /driver/dashboard")
    void loginAsDriverRedirectsToDriverDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "test.driver@transitflow.dev")
                        .param("password", "SecretPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/driver/dashboard"));
    }

    @Test
    @DisplayName("Login as admin redirects to /admin/dashboard")
    void loginAsAdminRedirectsToAdminDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "test.admin@transitflow.dev")
                        .param("password", "SecretPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    @DisplayName("Deactivated user cannot log in and is redirected with error")
    void deactivatedUserCannotLogin() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "deactivated@transitflow.dev")
                        .param("password", "SecretPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=Your+account+has+been+deactivated.+Please+contact+support."));
    }
}
