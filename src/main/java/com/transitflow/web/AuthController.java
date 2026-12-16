package com.transitflow.web;

import com.transitflow.domain.model.User;
import com.transitflow.dto.ChangePasswordForm;
import com.transitflow.dto.ForgotPasswordForm;
import com.transitflow.dto.PassengerRegistrationForm;
import com.transitflow.dto.ProfileUpdateForm;
import com.transitflow.dto.ResetPasswordForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.auth.PasswordResetService;
import com.transitflow.service.auth.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller handling user authentication, registration, password reset, and personal profile views.
 */
@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserService userService;
    private final PasswordResetService passwordResetService;
    private final CurrentUserService currentUserService;

    public AuthController(UserService userService,
                          PasswordResetService passwordResetService,
                          CurrentUserService currentUserService) {
        this.userService = userService;
        this.passwordResetService = passwordResetService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", error.isEmpty() ? "Invalid email or password." : error);
        }
        if (logout != null) {
            model.addAttribute("infoMessage", "You have been successfully logged out.");
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("form", new PassengerRegistrationForm("", "", "", ""));
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerPassenger(@Valid @ModelAttribute("form") PassengerRegistrationForm form,
                                    BindingResult bindingResult,
                                    RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            userService.registerPassenger(form);
            redirectAttributes.addFlashAttribute("successMessage", "Registration successful! You may now sign in.");
            return "redirect:/login";
        } catch (Exception ex) {
            bindingResult.rejectValue("email", "error.email", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model) {
        model.addAttribute("form", new ForgotPasswordForm(""));
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(@Valid @ModelAttribute("form") ForgotPasswordForm form,
                                       BindingResult bindingResult,
                                       RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/forgot-password";
        }
        try {
            passwordResetService.createResetToken(form.email());
        } catch (Exception ex) {
            log.info("Password reset requested for unrecognized email: {}", form.email());
        }
        redirectAttributes.addFlashAttribute("infoMessage",
                "If an account with that email exists, a password reset link has been dispatched.");
        return "redirect:/login";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam("token") String token, Model model) {
        model.addAttribute("form", new ResetPasswordForm(token, "", ""));
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String handleResetPassword(@Valid @ModelAttribute("form") ResetPasswordForm form,
                                      BindingResult bindingResult,
                                      RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/reset-password";
        }
        try {
            passwordResetService.resetPassword(form.token(), form.newPassword(), form.confirmPassword());
            redirectAttributes.addFlashAttribute("successMessage", "Your password has been successfully reset. Please sign in.");
            return "redirect:/login";
        } catch (Exception ex) {
            bindingResult.reject("error.reset", ex.getMessage());
            return "auth/reset-password";
        }
    }

    @GetMapping("/profile")
    public String profilePage(Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        model.addAttribute("user", user);
        model.addAttribute("form", new ProfileUpdateForm(user.getFullName(), ""));
        return "auth/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("form") ProfileUpdateForm form,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        User user = currentUserService.getRequiredCurrentUser();
        if (bindingResult.hasErrors()) {
            model.addAttribute("user", user);
            return "auth/profile";
        }
        userService.updateProfile(user.getId(), form);
        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully.");
        return "redirect:/profile";
    }

    @GetMapping("/change-password")
    public String changePasswordPage(Model model) {
        model.addAttribute("form", new ChangePasswordForm("", "", ""));
        return "auth/change-password";
    }

    @PostMapping("/change-password")
    public String handleChangePassword(@Valid @ModelAttribute("form") ChangePasswordForm form,
                                       BindingResult bindingResult,
                                       RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/change-password";
        }
        try {
            User user = currentUserService.getRequiredCurrentUser();
            userService.changePassword(user.getId(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Password changed successfully.");
            return "redirect:/profile";
        } catch (Exception ex) {
            bindingResult.reject("error.password", ex.getMessage());
            return "auth/change-password";
        }
    }
}
