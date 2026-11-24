package com.transitflow.web;

import com.transitflow.domain.model.FareRule;
import com.transitflow.dto.FareRuleForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.fare.FareService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Super-Admin controller for configuring per-category journey pricing rules per PRD §6.9 and §6.13.
 */
@Controller
@RequestMapping("/admin/fare-rules")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminFareRuleController {

    private final FareService fareService;
    private final CurrentUserService currentUserService;

    public AdminFareRuleController(FareService fareService, CurrentUserService currentUserService) {
        this.fareService = fareService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listFareRules(Model model) {
        model.addAttribute("rules", fareService.listAllRules());
        return "admin/fare-rules/list";
    }

    @GetMapping("/{id}/edit")
    public String editRuleForm(@PathVariable("id") Long id, Model model) {
        FareRule rule = fareService.getRuleById(id);
        model.addAttribute("rule", rule);
        model.addAttribute("form", new FareRuleForm(
                rule.getBaseRatePerKm(),
                rule.getCategoryMultiplier(),
                rule.getReservationFee(),
                rule.getMinimumFare(),
                rule.getFlatFareDistanceThresholdKm(),
                rule.getFlatFareRate(),
                rule.isActive()
        ));
        return "admin/fare-rules/edit";
    }

    @PostMapping("/{id}/edit")
    public String updateRule(@PathVariable("id") Long id,
                             @Valid @ModelAttribute("form") FareRuleForm form,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("rule", fareService.getRuleById(id));
            return "admin/fare-rules/edit";
        }
        try {
            Long actorId = currentUserService.getRequiredCurrentUserId();
            fareService.updateRule(id, form, actorId);
            redirectAttributes.addFlashAttribute("successMessage", "Fare rule updated successfully");
            return "redirect:/admin/fare-rules";
        } catch (Exception ex) {
            bindingResult.reject("error.fareRule", ex.getMessage());
            model.addAttribute("rule", fareService.getRuleById(id));
            return "admin/fare-rules/edit";
        }
    }
}
