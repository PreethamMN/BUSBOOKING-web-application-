package com.transitflow.web;

import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Admin;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminBusControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setupTestData() {
        if (!userRepository.existsByEmail("admin@transitflow.dev")) {
            Admin admin = new Admin("Transport Admin", "admin@transitflow.dev",
                    passwordEncoder.encode("AdminPass@123"), Role.TRANSPORT_ADMIN);
            userRepository.save(admin);
        }
    }

    @Test
    @WithMockUser(username = "passenger1@transitflow.dev", roles = {"PASSENGER"})
    @DisplayName("Passenger cannot POST to admin bus creation endpoint (403 Forbidden)")
    void passengerCannotCreateBus() throws Exception {
        mockMvc.perform(post("/admin/buses/new")
                        .with(csrf())
                        .param("registrationNumber", "KA-01-XX-9999")
                        .param("category", "AC")
                        .param("capacity", "40")
                        .param("seatsPerRow", "4")
                        .param("amenities", "WiFi"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@transitflow.dev", roles = {"TRANSPORT_ADMIN"})
    @DisplayName("Transport admin can POST to admin bus creation endpoint (302 Redirect)")
    void adminCanCreateBus() throws Exception {
        mockMvc.perform(post("/admin/buses/new")
                        .with(csrf())
                        .param("registrationNumber", "KA-01-ADM-1111")
                        .param("category", "AC")
                        .param("capacity", "40")
                        .param("seatsPerRow", "4")
                        .param("amenities", "WiFi"))
                .andExpect(status().is3xxRedirection());
    }
}
