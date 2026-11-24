package com.transitflow.web;

import com.transitflow.domain.model.User;
import com.transitflow.service.auth.CurrentUserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller for driver portal dashboard.
 */
@Controller
@RequestMapping("/driver")
@PreAuthorize("hasRole('DRIVER')")
public class DriverDashboardController {

    private final CurrentUserService currentUserService;

    public DriverDashboardController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        model.addAttribute("user", user);
        return "driver/dashboard";
    }
}
