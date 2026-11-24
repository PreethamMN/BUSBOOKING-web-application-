package com.transitflow.web;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.User;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.RouteRepository;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.cancellation.CancellationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

/**
 * Controller for administrators to view, filter, and cancel passenger bookings per PRD §6.10 and §6.13.
 */
@Controller
@RequestMapping("/admin/bookings")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
public class AdminBookingController {

    private final BookingRepository bookingRepository;
    private final RouteRepository routeRepository;
    private final CancellationService cancellationService;
    private final CurrentUserService currentUserService;

    public AdminBookingController(BookingRepository bookingRepository,
                                  RouteRepository routeRepository,
                                  CancellationService cancellationService,
                                  CurrentUserService currentUserService) {
        this.bookingRepository = bookingRepository;
        this.routeRepository = routeRepository;
        this.cancellationService = cancellationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listBookings(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "routeId", required = false) Long routeId,
            @RequestParam(name = "status", required = false) BookingStatus status,
            @RequestParam(name = "reference", required = false) String reference,
            Model model) {

        List<Booking> bookings = bookingRepository.findAdminBookingsWithFilters(status, routeId, date, reference);

        model.addAttribute("bookings", bookings);
        model.addAttribute("routes", routeRepository.findAll());
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("selectedDate", date);
        model.addAttribute("selectedRouteId", routeId);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedReference", reference);

        return "admin/bookings/list";
    }

    @PostMapping("/{ref}/cancel")
    public String cancelBookingByAdmin(@PathVariable("ref") String ref,
                                       @RequestParam(name = "reason", required = false) String reason,
                                       RedirectAttributes ra) {
        User admin = currentUserService.getRequiredCurrentUser();
        try {
            cancellationService.cancel(ref, reason != null && !reason.isBlank() ? reason : "Admin cancellation", admin);
            ra.addFlashAttribute("successMessage", "Booking " + ref + " was cancelled successfully.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/bookings";
    }
}
