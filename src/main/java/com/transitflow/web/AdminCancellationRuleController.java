package com.transitflow.web;

import com.transitflow.domain.model.CancellationRule;
import com.transitflow.dto.CancellationRuleForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.cancellation.CancellationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller for Super Administrator management of cancellation refund policy rules.
 */
@Controller
@RequestMapping("/admin/cancellation-rules")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminCancellationRuleController {

    private final CancellationService cancellationService;
    private final CurrentUserService currentUserService;

    public AdminCancellationRuleController(CancellationService cancellationService,
                                           CurrentUserService currentUserService) {
        this.cancellationService = cancellationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listRules(Model model) {
        List<CancellationRule> rules = cancellationService.listRules();
        model.addAttribute("rules", rules);
        return "admin/cancellation-rules/list";
    }

    @GetMapping("/{id}/edit")
    public String editRuleForm(@PathVariable Long id, Model model) {
        CancellationRule rule = cancellationService.getRequiredRule(id);
        CancellationRuleForm form = new CancellationRuleForm(
                rule.getRefundPercentage(),
                rule.getDescription(),
                rule.isActive()
        );
        model.addAttribute("rule", rule);
        model.addAttribute("form", form);
        return "admin/cancellation-rules/edit";
    }

    @PostMapping("/{id}/edit")
    public String updateRule(@PathVariable Long id,
                             @Valid @ModelAttribute("form") CancellationRuleForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            CancellationRule rule = cancellationService.getRequiredRule(id);
            model.addAttribute("rule", rule);
            return "admin/cancellation-rules/edit";
        }

        Long actorId = currentUserService.getRequiredCurrentUserId();
        cancellationService.updateRule(id, form.refundPercentage(), form.description(), form.active(), actorId);
        ra.addFlashAttribute("successMessage", "Cancellation rule #" + id + " successfully updated.");
        return "redirect:/admin/cancellation-rules";
    }
}
