package com.transitflow.web;

import com.transitflow.domain.model.Schedule;
import com.transitflow.dto.ScheduleForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;

/**
 * Admin controller for managing recurring schedules and triggering batch trip generation.
 */
@Controller
@RequestMapping("/admin/schedules")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
public class AdminScheduleController {

    private final ScheduleService scheduleService;
    private final RouteService routeService;
    private final BusService busService;
    private final DriverService driverService;
    private final TripGenerationService tripGenerationService;
    private final CurrentUserService currentUserService;

    public AdminScheduleController(ScheduleService scheduleService,
                                   RouteService routeService,
                                   BusService busService,
                                   DriverService driverService,
                                   TripGenerationService tripGenerationService,
                                   CurrentUserService currentUserService) {
        this.scheduleService = scheduleService;
        this.routeService = routeService;
        this.busService = busService;
        this.driverService = driverService;
        this.tripGenerationService = tripGenerationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listSchedules(Model model) {
        model.addAttribute("schedules", scheduleService.listAllSchedules());
        return "admin/schedules/list";
    }

    @GetMapping("/new")
    public String newScheduleForm(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("form", new ScheduleForm(
                null, null, null, LocalTime.of(8, 0),
                EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
                today, today.plusMonths(3)
        ));
        populateReferenceData(model);
        return "admin/schedules/new";
    }

    @PostMapping("/new")
    public String createSchedule(@Valid @ModelAttribute("form") ScheduleForm form,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            populateReferenceData(model);
            return "admin/schedules/new";
        }
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            Schedule schedule = scheduleService.createSchedule(form, actorId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Schedule created successfully (ID: " + schedule.getId() + ")");
            return "redirect:/admin/schedules";
        } catch (Exception ex) {
            bindingResult.reject("error.schedule", ex.getMessage());
            populateReferenceData(model);
            return "admin/schedules/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editScheduleForm(@PathVariable("id") Long id, Model model) {
        Schedule schedule = scheduleService.getRequiredSchedule(id);
        model.addAttribute("schedule", schedule);
        model.addAttribute("form", new ScheduleForm(
                schedule.getRoute().getId(),
                schedule.getDefaultBus().getId(),
                schedule.getDefaultDriver().getId(),
                schedule.getDepartureTime(),
                schedule.getDaysOfWeek(),
                schedule.getValidFrom(),
                schedule.getValidTo()
        ));
        populateReferenceData(model);
        return "admin/schedules/edit";
    }

    @PostMapping("/{id}/edit")
    public String updateSchedule(@PathVariable("id") Long id,
                                 @Valid @ModelAttribute("form") ScheduleForm form,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("schedule", scheduleService.getRequiredSchedule(id));
            populateReferenceData(model);
            return "admin/schedules/edit";
        }
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            scheduleService.updateSchedule(id, form, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Schedule updated successfully");
            return "redirect:/admin/schedules";
        } catch (Exception ex) {
            bindingResult.reject("error.schedule", ex.getMessage());
            model.addAttribute("schedule", scheduleService.getRequiredSchedule(id));
            populateReferenceData(model);
            return "admin/schedules/edit";
        }
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateSchedule(@PathVariable("id") Long id,
                                     RedirectAttributes redirectAttributes) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        scheduleService.deactivateSchedule(id, actorId);
        redirectAttributes.addFlashAttribute("successMessage", "Schedule deactivated");
        return "redirect:/admin/schedules";
    }

    @PostMapping("/generate")
    public String triggerTripGeneration(RedirectAttributes redirectAttributes) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        TripGenerationService.GenerationSummary summary = tripGenerationService.generateTrips(actorId);
        redirectAttributes.addFlashAttribute("successMessage",
                "Trip generation completed: " + summary.generatedCount() + " new trips generated, " +
                        summary.skippedCount() + " skipped/existing.");
        if (!summary.warnings().isEmpty()) {
            redirectAttributes.addFlashAttribute("warningMessage",
                    summary.warnings().size() + " trips had scheduling conflicts and were skipped.");
        }
        return "redirect:/admin/schedules";
    }

    private void populateReferenceData(Model model) {
        model.addAttribute("routes", routeService.listAllRoutes());
        model.addAttribute("buses", busService.listAllBuses().stream().filter(b -> b.isOperational()).toList());
        model.addAttribute("drivers", driverService.listAllDrivers());
        model.addAttribute("allDaysOfWeek", DayOfWeek.values());
    }
}
