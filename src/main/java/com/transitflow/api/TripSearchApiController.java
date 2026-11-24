package com.transitflow.api;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.BusSearchRequest;
import com.transitflow.dto.DepartureWindow;
import com.transitflow.dto.SearchSort;
import com.transitflow.dto.SeatView;
import com.transitflow.dto.TripSearchResult;
import com.transitflow.service.booking.SearchService;
import com.transitflow.service.transport.TripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
@Tag(name = "Trip Search & Seat API", description = "Public API endpoints for bus discovery and seat map views")
public class TripSearchApiController {

    private final SearchService searchService;
    private final TripService tripService;

    public TripSearchApiController(SearchService searchService, TripService tripService) {
        this.searchService = searchService;
        this.tripService = tripService;
    }

    @GetMapping("/search")
    @Operation(summary = "Search scheduled journeys by origin, destination, and date with filtering and sorting")
    public ResponseEntity<List<TripSearchResult>> searchTrips(
            @RequestParam("source") String source,
            @RequestParam("destination") String destination,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(value = "category", required = false) BusCategory category,
            @RequestParam(value = "window", required = false) DepartureWindow window,
            @RequestParam(value = "sort", required = false) SearchSort sort) {

        BusSearchRequest request = new BusSearchRequest(source, destination, date, category, window, sort);
        List<TripSearchResult> results = searchService.search(request);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}/seats")
    @Operation(summary = "Get seat map and real-time availability for a trip")
    public ResponseEntity<List<SeatView>> getTripSeats(@PathVariable("id") Long id) {
        Trip trip = tripService.getRequiredTrip(id);
        List<SeatView> seats = searchService.getTripSeatViews(id, trip.getBus().getSeatsPerRow());
        return ResponseEntity.ok(seats);
    }
}
