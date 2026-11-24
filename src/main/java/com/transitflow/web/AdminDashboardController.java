package com.transitflow.web;

import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.User;
import com.transitflow.dto.AdminCreationForm;
import com.transitflow.dto.DriverCreationForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.auth.UserService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller for transport administrator portal and user management.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
public class AdminDashboardController {

    private final UserService userService;
    private final CurrentUserService currentUserService;
    private final com.transitflow.service.report.DashboardService dashboardService;

    public AdminDashboardController(UserService userService,
                                    CurrentUserService currentUserService,
                                    com.transitflow.service.report.DashboardService dashboardService) {
        this.userService = userService;
        this.currentUserService = currentUserService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        model.addAttribute("user", user);
        model.addAttribute("metrics", dashboardService.getMetrics());
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String listUsers(Model model) {
        model.addAttribute("users", userService.listAllUsers());
        return "admin/users";
    }

    @GetMapping("/drivers/new")
    public String newDriverForm(Model model) {
        model.addAttribute("form", new DriverCreationForm("", "", "", "", "", null));
        return "admin/new-driver";
    }

    @PostMapping("/drivers/new")
    public String createDriver(@Valid @ModelAttribute("form") DriverCreationForm form,
                               BindingResult bindingResult,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "admin/new-driver";
        }
        try {
            userService.createDriver(form);
            redirectAttributes.addFlashAttribute("successMessage", "Driver created successfully.");
            return "redirect:/admin/users";
        } catch (Exception ex) {
            bindingResult.reject("error.driver", ex.getMessage());
            return "admin/new-driver";
        }
    }

    @GetMapping("/admins/new")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public String newAdminForm(Model model) {
        model.addAttribute("form", new AdminCreationForm("", "", "", Role.TRANSPORT_ADMIN));
        model.addAttribute("roles", new Role[]{Role.TRANSPORT_ADMIN, Role.SUPER_ADMIN});
        return "admin/new-admin";
    }

    @PostMapping("/admins/new")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public String createAdmin(@Valid @ModelAttribute("form") AdminCreationForm form,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", new Role[]{Role.TRANSPORT_ADMIN, Role.SUPER_ADMIN});
            return "admin/new-admin";
        }
        try {
            userService.createAdmin(form);
            redirectAttributes.addFlashAttribute("successMessage", "Administrator created successfully.");
            return "redirect:/admin/users";
        } catch (Exception ex) {
            bindingResult.reject("error.admin", ex.getMessage());
            model.addAttribute("roles", new Role[]{Role.TRANSPORT_ADMIN, Role.SUPER_ADMIN});
            return "admin/new-admin";
        }
    }

    @PostMapping("/users/{id}/activate")
    public String activateUser(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        userService.activateUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "User account activated.");
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/deactivate")
    public String deactivateUser(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        userService.deactivateUser(id);
        redirectAttributes.addFlashAttribute("warningMessage", "User account deactivated.");
        return "redirect:/admin/users";
    }
}
