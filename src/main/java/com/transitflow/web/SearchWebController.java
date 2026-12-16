package com.transitflow.web;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.BusSearchRequest;
import com.transitflow.dto.DepartureWindow;
import com.transitflow.dto.SearchSort;
import com.transitflow.dto.SeatView;
import com.transitflow.dto.TripSearchResult;
import com.transitflow.service.booking.SearchService;
import com.transitflow.service.fare.FareBreakdown;
import com.transitflow.service.fare.FareService;
import com.transitflow.service.transport.RouteService;
import com.transitflow.service.transport.TripService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * Public and passenger web controller for searching journeys, viewing trip details, and browsing seat maps.
 */
@Controller
public class SearchWebController {

    private final SearchService searchService;
    private final TripService tripService;
    private final RouteService routeService;
    private final FareService fareService;

    public SearchWebController(SearchService searchService,
                               TripService tripService,
                               RouteService routeService,
                               FareService fareService) {
        this.searchService = searchService;
        this.tripService = tripService;
        this.routeService = routeService;
        this.fareService = fareService;
    }

    @GetMapping("/search")
    public String searchBuses(
            @RequestParam(value = "source", required = false) String source,
            @RequestParam(value = "destination", required = false) String destination,
            @RequestParam(value = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(value = "category", required = false) BusCategory category,
            @RequestParam(value = "window", required = false) DepartureWindow window,
            @RequestParam(value = "sort", required = false) SearchSort sort,
            Model model) {

        model.addAttribute("categories", BusCategory.values());
        model.addAttribute("windows", DepartureWindow.values());
        model.addAttribute("sorts", SearchSort.values());
        model.addAttribute("source", source);
        model.addAttribute("destination", destination);
        model.addAttribute("date", date != null ? date : LocalDate.now());
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedWindow", window);
        model.addAttribute("selectedSort", sort != null ? sort : SearchSort.DEPARTURE);
        model.addAttribute("activeRoutes", routeService.listActiveRoutes());
        model.addAttribute("availableLocations", routeService.listKnownLocations());

        if (source != null && !source.isBlank() && destination != null && !destination.isBlank() && date != null) {
            try {
                BusSearchRequest request = new BusSearchRequest(source, destination, date, category, window, sort);
                List<TripSearchResult> results = searchService.search(request);
                model.addAttribute("results", results);
                model.addAttribute("searched", true);

                if (results.isEmpty()) {
                    model.addAttribute("matchingRoutes", routeService.searchRoutes(source, destination));
                    searchService.findNextAvailableDate(source, destination, date)
                            .ifPresent(nextDate -> model.addAttribute("nextAvailableDate", nextDate));
                }
            } catch (Exception ex) {
                model.addAttribute("errorMessage", ex.getMessage());
                model.addAttribute("results", Collections.emptyList());
                model.addAttribute("searched", true);
            }
        } else {
            model.addAttribute("searched", false);
        }

        return "passenger/search";
    }

    @GetMapping("/trips/{id}")
    public String tripDetail(@PathVariable("id") Long id, Model model) {
        Trip trip = tripService.getRequiredTrip(id);
        FareBreakdown fareQuote = fareService.quote(trip, 1);

        model.addAttribute("trip", trip);
        model.addAttribute("fareQuote", fareQuote);
        return "passenger/trip-detail";
    }

    @GetMapping({"/trips/{id}/seats", "/search/trips/{id}/seats"})
    public String seatMap(@PathVariable("id") Long id, Model model) {
        Trip trip = tripService.getRequiredTrip(id);
        FareBreakdown fareQuote = fareService.quote(trip, 1);
        List<SeatView> seats = searchService.getTripSeatViews(id, trip.getBus().getSeatsPerRow());

        model.addAttribute("trip", trip);
        model.addAttribute("fareQuote", fareQuote);
        model.addAttribute("seats", seats);
        model.addAttribute("seatsPerRow", trip.getBus().getSeatsPerRow());
        return "passenger/seat-map";
    }
}
