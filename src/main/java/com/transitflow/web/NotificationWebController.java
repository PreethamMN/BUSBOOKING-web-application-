package com.transitflow.web;

import com.transitflow.domain.model.Notification;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.notification.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller allowing logged-in users to view and interact with their in-app notifications per PRD §6.12.
 */
@Controller
@RequestMapping("/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationWebController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public NotificationWebController(NotificationService notificationService,
                                     CurrentUserService currentUserService) {
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listNotifications(Model model) {
        Long userId = currentUserService.getRequiredCurrentUserId();
        List<Notification> notifications = notificationService.getUserNotifications(userId);
        long unreadCount = notificationService.getUnreadCount(userId);

        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", unreadCount);
        return "notifications/list";
    }

    @PostMapping("/{id}/read")
    public String markAsRead(@PathVariable("id") Long id, RedirectAttributes ra) {
        Long userId = currentUserService.getRequiredCurrentUserId();
        notificationService.markAsRead(id, userId);
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllAsRead(RedirectAttributes ra) {
        Long userId = currentUserService.getRequiredCurrentUserId();
        notificationService.markAllAsRead(userId);
        ra.addFlashAttribute("successMessage", "All notifications marked as read.");
        return "redirect:/notifications";
    }
}
