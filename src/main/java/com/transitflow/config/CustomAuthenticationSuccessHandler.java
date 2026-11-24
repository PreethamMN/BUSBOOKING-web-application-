package com.transitflow.config;

import com.transitflow.service.auth.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Handles successful authentication: resets failed login attempts and redirects to role dashboard.
 * OOP Pattern: State / Polymorphism via user.dashboardPath().
 */
@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final UserService userService;

    public CustomAuthenticationSuccessHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        userService.recordSuccessfulLogin(authentication.getName());

        if (authentication.getPrincipal() instanceof TransitFlowUserDetails userDetails) {
            response.sendRedirect(userDetails.getDashboardPath());
        } else {
            response.sendRedirect("/");
        }
    }
}
