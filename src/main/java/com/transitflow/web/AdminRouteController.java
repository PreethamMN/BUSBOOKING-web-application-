package com.transitflow.web;

import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Route;
import com.transitflow.dto.BusStopForm;
import com.transitflow.dto.RouteForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.RouteService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Web Controller managing bus routes and intermediate stops.
 * Implements server-side dynamic row additions/removals requiring zero JavaScript.
 */
@Controller
@RequestMapping("/admin/routes")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
public class AdminRouteController {

    private final RouteService routeService;
    private final CurrentUserService currentUserService;

    public AdminRouteController(RouteService routeService, CurrentUserService currentUserService) {
        this.routeService = routeService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listRoutes(Model model) {
        model.addAttribute("routes", routeService.listAllRoutes());
        return "admin/routes/list";
    }

    @GetMapping("/new")
    public String newRouteForm(Model model) {
        List<BusStopForm> defaultStops = new ArrayList<>();
        defaultStops.add(new BusStopForm("Origin Station", 1, BigDecimal.ZERO, 0, 12.9716, 77.5946));
        defaultStops.add(new BusStopForm("Destination Terminal", 2, new BigDecimal("100.00"), 120, 13.0827, 80.2707));

        model.addAttribute("form", new RouteForm("RT-101", "Bangalore", "Chennai", new BigDecimal("100.00"), 120, defaultStops));
        return "admin/routes/new";
    }

    @PostMapping(value = "/new", params = "action=addStop")
    public String addStopRowNew(@ModelAttribute("form") RouteForm form, Model model) {
        List<BusStopForm> currentStops = new ArrayList<>(form.stops());
        int nextOrder = currentStops.size() + 1;
        BigDecimal lastDist = currentStops.isEmpty() ? BigDecimal.ZERO : currentStops.getLast().distanceFromSourceKm();
        currentStops.add(new BusStopForm("", nextOrder, lastDist.add(new BigDecimal("10.00")), 15, null, null));

        model.addAttribute("form", new RouteForm(form.code(), form.source(), form.destination(), form.distanceKm(), form.estDurationMinutes(), currentStops));
        return "admin/routes/new";
    }

    @PostMapping(value = "/new", params = "action=removeStop")
    public String removeStopRowNew(@RequestParam("stopIndex") int stopIndex,
                                   @ModelAttribute("form") RouteForm form,
                                   Model model) {
        List<BusStopForm> currentStops = new ArrayList<>(form.stops());
        if (stopIndex >= 0 && stopIndex < currentStops.size() && currentStops.size() > 2) {
            currentStops.remove(stopIndex);
            // Re-order remaining stops
            List<BusStopForm> reordered = new ArrayList<>();
            for (int i = 0; i < currentStops.size(); i++) {
                BusStopForm s = currentStops.get(i);
                reordered.add(new BusStopForm(s.stopName(), i + 1, s.distanceFromSourceKm(), s.minutesFromDeparture(), s.latitude(), s.longitude()));
            }
            currentStops = reordered;
        }
        model.addAttribute("form", new RouteForm(form.code(), form.source(), form.destination(), form.distanceKm(), form.estDurationMinutes(), currentStops));
        return "admin/routes/new";
    }

    @PostMapping("/new")
    public String createRoute(@Valid @ModelAttribute("form") RouteForm form,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        if (bindingResult.hasErrors()) {
            return "admin/routes/new";
        }
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            Route route = routeService.createRoute(form, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Route created: " + route.getCode());
            return "redirect:/admin/routes/" + route.getId();
        } catch (Exception ex) {
            bindingResult.reject("error.route", ex.getMessage());
            return "admin/routes/new";
        }
    }

    @GetMapping("/{id}")
    public String routeDetails(@PathVariable("id") Long id, Model model) {
        Route route = routeService.getRouteById(id);
        model.addAttribute("route", route);
        return "admin/routes/detail";
    }

    @GetMapping("/{id}/edit")
    public String editRouteForm(@PathVariable("id") Long id, Model model) {
        Route route = routeService.getRouteById(id);
        List<BusStopForm> stopForms = route.getStops().stream()
                .map(s -> new BusStopForm(s.getStopName(), s.getStopOrder(), s.getDistanceFromSourceKm(), s.getMinutesFromDeparture(), s.getLatitude(), s.getLongitude()))
                .toList();

        model.addAttribute("routeId", id);
        model.addAttribute("form", new RouteForm(route.getCode(), route.getSource(), route.getDestination(), route.getDistanceKm(), route.getEstDurationMinutes(), stopForms));
        return "admin/routes/edit";
    }

    @PostMapping(value = "/{id}/edit", params = "action=addStop")
    public String addStopRowEdit(@PathVariable("id") Long id,
                                 @ModelAttribute("form") RouteForm form,
                                 Model model) {
        List<BusStopForm> currentStops = new ArrayList<>(form.stops());
        int nextOrder = currentStops.size() + 1;
        BigDecimal lastDist = currentStops.isEmpty() ? BigDecimal.ZERO : currentStops.getLast().distanceFromSourceKm();
        currentStops.add(new BusStopForm("", nextOrder, lastDist.add(new BigDecimal("10.00")), 15, null, null));

        model.addAttribute("routeId", id);
        model.addAttribute("form", new RouteForm(form.code(), form.source(), form.destination(), form.distanceKm(), form.estDurationMinutes(), currentStops));
        return "admin/routes/edit";
    }

    @PostMapping(value = "/{id}/edit", params = "action=removeStop")
    public String removeStopRowEdit(@PathVariable("id") Long id,
                                    @RequestParam("stopIndex") int stopIndex,
                                    @ModelAttribute("form") RouteForm form,
                                    Model model) {
        List<BusStopForm> currentStops = new ArrayList<>(form.stops());
        if (stopIndex >= 0 && stopIndex < currentStops.size() && currentStops.size() > 2) {
            currentStops.remove(stopIndex);
            List<BusStopForm> reordered = new ArrayList<>();
            for (int i = 0; i < currentStops.size(); i++) {
                BusStopForm s = currentStops.get(i);
                reordered.add(new BusStopForm(s.stopName(), i + 1, s.distanceFromSourceKm(), s.minutesFromDeparture(), s.latitude(), s.longitude()));
            }
            currentStops = reordered;
        }
        model.addAttribute("routeId", id);
        model.addAttribute("form", new RouteForm(form.code(), form.source(), form.destination(), form.distanceKm(), form.estDurationMinutes(), currentStops));
        return "admin/routes/edit";
    }

    @PostMapping("/{id}/edit")
    public String updateRoute(@PathVariable("id") Long id,
                              @Valid @ModelAttribute("form") RouteForm form,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("routeId", id);
            return "admin/routes/edit";
        }
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            routeService.updateRoute(id, form, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Route updated successfully.");
            return "redirect:/admin/routes/" + id;
        } catch (Exception ex) {
            bindingResult.reject("error.route", ex.getMessage());
            model.addAttribute("routeId", id);
            return "admin/routes/edit";
        }
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateRoute(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        routeService.deactivateRoute(id, actorId);
        redirectAttributes.addFlashAttribute("warningMessage", "Route deactivated.");
        return "redirect:/admin/routes/" + id;
    }

    @PostMapping("/{id}/activate")
    public String activateRoute(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        routeService.activateRoute(id, actorId);
        redirectAttributes.addFlashAttribute("successMessage", "Route activated.");
        return "redirect:/admin/routes/" + id;
    }
}
