package com.transitflow.web;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.SeatView;
import com.transitflow.dto.TripSearchResult;
import com.transitflow.service.booking.SearchService;
import com.transitflow.service.fare.FareBreakdown;
import com.transitflow.service.fare.FareService;
import com.transitflow.service.transport.RouteService;
import com.transitflow.service.transport.TripService;
import com.transitflow.util.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SearchWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TripService tripService;

    @Test
    @DisplayName("Public search landing page renders successfully (200 OK)")
    void getSearch_rendersPage() throws Exception {
        mockMvc.perform(get("/search"))
                .andExpect(status().isOk())
                .andExpect(view().name("passenger/search"))
                .andExpect(model().attributeExists("categories", "windows", "sorts"));
    }

    @Test
    @DisplayName("Search with query parameters renders results table")
    void searchWithParams_rendersResults() throws Exception {
        mockMvc.perform(get("/search")
                        .param("source", "Bangalore")
                        .param("destination", "Mysore")
                        .param("date", LocalDate.now().plusDays(2).toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("passenger/search"))
                .andExpect(model().attribute("searched", true));
    }
}
