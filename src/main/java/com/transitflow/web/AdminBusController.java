package com.transitflow.web;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.BusStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.dto.BusForm;
import com.transitflow.dto.BusMaintenanceForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.BusService;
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
import java.time.LocalDate;

/**
 * Web Controller managing bus fleet CRUD and maintenance records.
 */
@Controller
@RequestMapping("/admin/buses")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
public class AdminBusController {

    private final BusService busService;
    private final CurrentUserService currentUserService;

    public AdminBusController(BusService busService, CurrentUserService currentUserService) {
        this.busService = busService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listBuses(Model model) {
        model.addAttribute("buses", busService.listAllBuses());
        return "admin/buses/list";
    }

    @GetMapping("/new")
    public String newBusForm(Model model) {
        model.addAttribute("form", new BusForm("", BusCategory.EXPRESS, 40, 4, "WiFi, Charging Ports"));
        model.addAttribute("categories", BusCategory.values());
        return "admin/buses/new";
    }

    @PostMapping("/new")
    public String createBus(@Valid @ModelAttribute("form") BusForm form,
                            BindingResult bindingResult,
                            RedirectAttributes redirectAttributes,
                            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", BusCategory.values());
            return "admin/buses/new";
        }
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            Bus bus = busService.createBus(form, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Bus registered: " + bus.getRegistrationNumber());
            return "redirect:/admin/buses/" + bus.getId();
        } catch (Exception ex) {
            bindingResult.reject("error.bus", ex.getMessage());
            model.addAttribute("categories", BusCategory.values());
            return "admin/buses/new";
        }
    }

    @GetMapping("/{id}")
    public String busDetails(@PathVariable("id") Long id, Model model) {
        Bus bus = busService.getBusById(id);
        model.addAttribute("bus", bus);
        model.addAttribute("maintenanceForm", new BusMaintenanceForm(LocalDate.now(), null, "", BigDecimal.ZERO));
        return "admin/buses/detail";
    }

    @GetMapping("/{id}/edit")
    public String editBusForm(@PathVariable("id") Long id, Model model) {
        Bus bus = busService.getBusById(id);
        model.addAttribute("busId", id);
        model.addAttribute("form", new BusForm(bus.getRegistrationNumber(), bus.getCategory(), bus.getCapacity(), bus.getSeatsPerRow(), bus.getAmenities()));
        model.addAttribute("categories", BusCategory.values());
        return "admin/buses/edit";
    }

    @PostMapping("/{id}/edit")
    public String updateBus(@PathVariable("id") Long id,
                            @Valid @ModelAttribute("form") BusForm form,
                            BindingResult bindingResult,
                            RedirectAttributes redirectAttributes,
                            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("busId", id);
            model.addAttribute("categories", BusCategory.values());
            return "admin/buses/edit";
        }
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            busService.updateBus(id, form, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Bus specifications updated.");
            return "redirect:/admin/buses/" + id;
        } catch (Exception ex) {
            bindingResult.reject("error.bus", ex.getMessage());
            model.addAttribute("busId", id);
            model.addAttribute("categories", BusCategory.values());
            return "admin/buses/edit";
        }
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateBus(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        busService.deactivateBus(id, actorId);
        redirectAttributes.addFlashAttribute("warningMessage", "Bus deactivated.");
        return "redirect:/admin/buses/" + id;
    }

    @PostMapping("/{id}/activate")
    public String activateBus(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        busService.changeStatus(id, BusStatus.OPERATIONAL, actorId);
        redirectAttributes.addFlashAttribute("successMessage", "Bus marked operational.");
        return "redirect:/admin/buses/" + id;
    }

    @PostMapping("/{id}/maintenance")
    public String addMaintenance(@PathVariable("id") Long id,
                                 @Valid @ModelAttribute("maintenanceForm") BusMaintenanceForm form,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid maintenance entry data.");
            return "redirect:/admin/buses/" + id;
        }
        Long actorId = currentUserService.getRequiredCurrentUserId();
        busService.addMaintenance(id, form, actorId);
        redirectAttributes.addFlashAttribute("infoMessage", "Maintenance log recorded and bus marked under maintenance.");
        return "redirect:/admin/buses/" + id;
    }

    @PostMapping("/{id}/maintenance/{mId}/complete")
    public String completeMaintenance(@PathVariable("id") Long id,
                                      @PathVariable("mId") Long mId,
                                      @RequestParam("endDate") LocalDate endDate,
                                      RedirectAttributes redirectAttributes) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        busService.completeMaintenance(mId, endDate, actorId);
        redirectAttributes.addFlashAttribute("successMessage", "Maintenance completed and bus restored to operational status.");
        return "redirect:/admin/buses/" + id;
    }
}
