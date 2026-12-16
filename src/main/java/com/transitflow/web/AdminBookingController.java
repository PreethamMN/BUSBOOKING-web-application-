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
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            Model model) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        String normalizedRef = (reference != null && !reference.isBlank()) ? reference.trim() : null;

        org.springframework.data.domain.Page<Long> idPage = bookingRepository.findAdminBookingIdsPaged(
                status, routeId, date, normalizedRef, org.springframework.data.domain.PageRequest.of(safePage, safeSize));

        List<Booking> bookings = idPage.isEmpty()
                ? java.util.Collections.emptyList()
                : bookingRepository.findAllByIdInWithDetails(idPage.getContent());

        model.addAttribute("bookings", bookings);
        model.addAttribute("bookingPage", idPage);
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
