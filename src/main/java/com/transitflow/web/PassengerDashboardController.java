package com.transitflow.web;

import com.transitflow.domain.model.User;
import com.transitflow.service.auth.CurrentUserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller for passenger portal dashboard.
 */
@Controller
@RequestMapping("/passenger")
@PreAuthorize("hasRole('PASSENGER')")
public class PassengerDashboardController {

    private final CurrentUserService currentUserService;

    public PassengerDashboardController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        model.addAttribute("user", user);
        return "passenger/dashboard";
    }
}
