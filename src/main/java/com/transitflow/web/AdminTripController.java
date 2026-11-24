package com.transitflow.web;

import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.TripSeat;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.BusService;
import com.transitflow.service.transport.DriverService;
import com.transitflow.service.transport.RouteService;
import com.transitflow.service.transport.TripService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

/**
 * Admin controller for managing individual journey instances (trips), bus/driver swaps, and cancellations.
 */
@Controller
@RequestMapping("/admin/trips")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
public class AdminTripController {

    private final TripService tripService;
    private final RouteService routeService;
    private final BusService busService;
    private final DriverService driverService;
    private final CurrentUserService currentUserService;

    public AdminTripController(TripService tripService,
                               RouteService routeService,
                               BusService busService,
                               DriverService driverService,
                               CurrentUserService currentUserService) {
        this.tripService = tripService;
        this.routeService = routeService;
        this.busService = busService;
        this.driverService = driverService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listTrips(@RequestParam(value = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam(value = "routeId", required = false) Long routeId,
                            @RequestParam(value = "status", required = false) TripStatus status,
                            Model model) {
        model.addAttribute("trips", tripService.searchTrips(date, routeId, status));
        model.addAttribute("routes", routeService.listAllRoutes());
        model.addAttribute("statuses", TripStatus.values());
        model.addAttribute("selectedDate", date);
        model.addAttribute("selectedRouteId", routeId);
        model.addAttribute("selectedStatus", status);
        return "admin/trips/list";
    }

    @GetMapping("/{id}")
    public String tripDetail(@PathVariable("id") Long id, Model model) {
        Trip trip = tripService.getRequiredTrip(id);
        List<TripSeat> seats = tripService.getTripSeats(id);

        model.addAttribute("trip", trip);
        model.addAttribute("seats", seats);
        model.addAttribute("buses", busService.listAllBuses().stream().filter(b -> b.isOperational()).toList());
        model.addAttribute("drivers", driverService.listAllDrivers());
        return "admin/trips/detail";
    }

    @PostMapping("/{id}/reassign-bus")
    public String reassignBus(@PathVariable("id") Long id,
                              @RequestParam("busId") Long busId,
                              RedirectAttributes redirectAttributes) {
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            tripService.reassignBus(id, busId, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Bus successfully reassigned");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/trips/" + id;
    }

    @PostMapping("/{id}/reassign-driver")
    public String reassignDriver(@PathVariable("id") Long id,
                                @RequestParam("driverId") Long driverId,
                                RedirectAttributes redirectAttributes) {
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            tripService.reassignDriver(id, driverId, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Driver successfully reassigned");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/trips/" + id;
    }

    @PostMapping("/{id}/cancel")
    public String cancelTrip(@PathVariable("id") Long id,
                             @RequestParam("reason") String reason,
                             RedirectAttributes redirectAttributes) {
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            tripService.cancelTrip(id, reason, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Trip successfully cancelled");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/trips/" + id;
    }
}
