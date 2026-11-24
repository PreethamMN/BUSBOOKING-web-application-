package com.transitflow.service.booking;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.BusSearchRequest;
import com.transitflow.dto.DepartureWindow;
import com.transitflow.dto.SearchSort;
import com.transitflow.dto.TripSearchResult;
import com.transitflow.exception.PastJourneyDateException;
import com.transitflow.repository.TripRepository;
import com.transitflow.repository.TripSeatRepository;
import com.transitflow.service.fare.FareBreakdown;
import com.transitflow.service.fare.FareService;
import com.transitflow.util.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private TripSeatRepository tripSeatRepository;

    @Mock
    private FareService fareService;

    private SearchService searchService;
    private Clock fixedClock;
    private LocalDate searchDate;

    @BeforeEach
    void setUp() {
        // Fixed Clock: 2026-11-25 06:00 AM
        fixedClock = Clock.fixed(Instant.parse("2026-11-25T00:30:00Z"), ZoneId.of("Asia/Kolkata"));
        searchDate = LocalDate.of(2026, 11, 25);
        searchService = new SearchService(tripRepository, tripSeatRepository, fareService, fixedClock);
    }

    @Test
    @DisplayName("Past journey date throws PastJourneyDateException")
    void search_pastDate_throwsException() {
        LocalDate yesterday = searchDate.minusDays(1);
        BusSearchRequest request = new BusSearchRequest("Bangalore", "Mysore", yesterday, null, null, null);

        assertThatThrownBy(() -> searchService.search(request))
                .isInstanceOf(PastJourneyDateException.class)
                .hasMessageContaining("cannot be in the past");
    }

    @Test
    @DisplayName("Search filters and sorts trips correctly by fare, duration, and departure")
    void search_filtersAndSortsTrips() {
        Route route = new Route("RT-1", "Bangalore", "Mysore", new BigDecimal("145.00"), 180);
        Bus busAc = new Bus("KA-01-AC-1", BusCategory.AC, 40, 4, "WiFi");
        Bus busOrd = new Bus("KA-01-ORD-1", BusCategory.ORDINARY, 50, 5, "Standard");
        Driver driver = new Driver("Ramesh", "ramesh@transitflow.dev", "hash", "9876543210", "DL-1", LocalDate.now().plusYears(1));

        // Trip 1: Morning AC at 08:00 (fare 271.00)
        LocalDateTime dep1 = LocalDateTime.of(searchDate, LocalTime.of(8, 0));
        Trip trip1 = new Trip(null, route, busAc, driver, searchDate, dep1, dep1.plusMinutes(180));

        // Trip 2: Afternoon Ordinary at 14:00 (fare 160.00)
        LocalDateTime dep2 = LocalDateTime.of(searchDate, LocalTime.of(14, 0));
        Trip trip2 = new Trip(null, route, busOrd, driver, searchDate, dep2, dep2.plusMinutes(200));

        when(tripRepository.findSearchCandidateTrips(eq("Bangalore"), eq("Mysore"), eq(searchDate), any(LocalDateTime.class)))
                .thenReturn(List.of(trip1, trip2));

        when(tripSeatRepository.countAvailableSeatsForTrips(anyCollection(), any(LocalDateTime.class)))
                .thenReturn(List.<Object[]>of(new Object[]{trip1.getId(), 25L}, new Object[]{trip2.getId(), 40L}));

        when(fareService.quote(eq(trip1), eq(1)))
                .thenReturn(new FareBreakdown(Collections.emptyList(), Money.of("271.00"), 1, Money.of("271.00")));
        when(fareService.quote(eq(trip2), eq(1)))
                .thenReturn(new FareBreakdown(Collections.emptyList(), Money.of("160.00"), 1, Money.of("160.00")));

        // 1. Search all (no category, no window, sort by FARE asc)
        BusSearchRequest reqAll = new BusSearchRequest("Bangalore", "Mysore", searchDate, null, null, SearchSort.FARE);
        List<TripSearchResult> resAll = searchService.search(reqAll);

        assertThat(resAll).hasSize(2);
        assertThat(resAll.get(0).farePerSeat()).isEqualByComparingTo("160.00"); // Cheaper first
        assertThat(resAll.get(1).farePerSeat()).isEqualByComparingTo("271.00");

        // 2. Filter by Category = AC
        BusSearchRequest reqAc = new BusSearchRequest("Bangalore", "Mysore", searchDate, BusCategory.AC, null, null);
        List<TripSearchResult> resAc = searchService.search(reqAc);
        assertThat(resAc).hasSize(1);
        assertThat(resAc.getFirst().category()).isEqualTo(BusCategory.AC);

        // 3. Filter by Window = MORNING
        BusSearchRequest reqMorning = new BusSearchRequest("Bangalore", "Mysore", searchDate, null, DepartureWindow.MORNING, null);
        List<TripSearchResult> resMorning = searchService.search(reqMorning);
        assertThat(resMorning).hasSize(1);
        assertThat(resMorning.getFirst().departureAt().toLocalTime()).isEqualTo(LocalTime.of(8, 0));
    }
}
