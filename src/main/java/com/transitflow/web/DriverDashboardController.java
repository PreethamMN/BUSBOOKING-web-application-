package com.transitflow.web;

import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.User;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.TripService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller for driver portal dashboard, assigned trip views, and status advancement.
 */
@Controller
@RequestMapping("/driver")
@PreAuthorize("hasRole('DRIVER')")
public class DriverDashboardController {

    private final CurrentUserService currentUserService;
    private final TripService tripService;

    public DriverDashboardController(CurrentUserService currentUserService, TripService tripService) {
        this.currentUserService = currentUserService;
        this.tripService = tripService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        List<Trip> todayTrips = tripService.listTodayDriverTrips(user.getId());
        List<Trip> upcomingTrips = tripService.listUpcomingDriverTrips(user.getId());

        model.addAttribute("user", user);
        model.addAttribute("todayTrips", todayTrips);
        model.addAttribute("upcomingTrips", upcomingTrips);
        return "driver/dashboard";
    }

    @GetMapping("/trips")
    public String listTrips(Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        model.addAttribute("todayTrips", tripService.listTodayDriverTrips(user.getId()));
        model.addAttribute("upcomingTrips", tripService.listUpcomingDriverTrips(user.getId()));
        return "driver/trips";
    }

    @GetMapping("/trips/{id}")
    public String tripDetail(@PathVariable("id") Long id, Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        Trip trip = tripService.getRequiredTrip(id);

        if (!trip.getDriver().getId().equals(user.getId())) {
            throw new AccessDeniedToResourceException("You are not assigned to trip ID: " + id);
        }

        model.addAttribute("trip", trip);
        model.addAttribute("allowedStatuses", trip.getStatus().allowedNextStatuses());
        return "driver/trip-detail";
    }

    @PostMapping("/trips/{id}/status")
    public String updateStatus(@PathVariable("id") Long id,
                               @RequestParam("status") TripStatus nextStatus,
                               RedirectAttributes redirectAttributes) {
        User user = currentUserService.getRequiredCurrentUser();
        try {
            tripService.changeDriverTripStatus(id, nextStatus, user.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Trip status updated to " + nextStatus);
        } catch (AccessDeniedToResourceException ex) {
            throw ex;
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/driver/trips/" + id;
    }
}
