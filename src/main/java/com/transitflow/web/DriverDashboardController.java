package com.transitflow.web;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.BookingSeat;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.User;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.TripService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Controller for driver portal dashboard, assigned trip views, status advancement, and boarding pass verification.
 */
@Controller
@RequestMapping("/driver")
@PreAuthorize("hasRole('DRIVER')")
public class DriverDashboardController {

    private final CurrentUserService currentUserService;
    private final TripService tripService;
    private final BookingRepository bookingRepository;

    public DriverDashboardController(CurrentUserService currentUserService,
                                     TripService tripService,
                                     BookingRepository bookingRepository) {
        this.currentUserService = currentUserService;
        this.tripService = tripService;
        this.bookingRepository = bookingRepository;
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

    @PostMapping("/trips/{id}/verify")
    public String verifyBoardingPass(@PathVariable("id") Long id,
                                     @RequestParam("bookingReference") String bookingReference,
                                     RedirectAttributes redirectAttributes) {
        User user = currentUserService.getRequiredCurrentUser();
        Trip trip = tripService.getRequiredTrip(id);

        if (!trip.getDriver().getId().equals(user.getId())) {
            throw new AccessDeniedToResourceException("You are not assigned to trip ID: " + id);
        }

        String normalized = bookingReference != null ? bookingReference.trim().toUpperCase() : "";
        if (normalized.startsWith("TKT-")) {
            normalized = normalized.substring(4);
        }

        if (normalized.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please enter a booking reference or scan QR code.");
            return "redirect:/driver/trips/" + id;
        }

        Optional<Booking> bookingOpt = bookingRepository.findByReferenceWithDetails(normalized);
        if (bookingOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "No booking found for reference: " + normalized);
            return "redirect:/driver/trips/" + id;
        }

        Booking booking = bookingOpt.get();
        if (!booking.getTrip().getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Booking " + normalized + " belongs to a different trip (#" + booking.getTrip().getId() + ").");
            return "redirect:/driver/trips/" + id;
        }

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Booking " + normalized + " is NOT valid for boarding (Status: " + booking.getStatus() + ").");
            return "redirect:/driver/trips/" + id;
        }

        String seats = booking.getBookingSeats().stream()
                .map(BookingSeat::getSeatNumber)
                .collect(Collectors.joining(", "));

        redirectAttributes.addFlashAttribute("successMessage",
                "VERIFIED: " + booking.getPassenger().getFullName() + " (" + normalized + ") — Seats: " + seats);
        return "redirect:/driver/trips/" + id;
    }
}
