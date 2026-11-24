package com.transitflow.web;

import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.notification.NotificationService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Controller advice populating unread notification count across all views for logged-in users.
 */
@ControllerAdvice
public class NotificationControllerAdvice {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public NotificationControllerAdvice(NotificationService notificationService,
                                        CurrentUserService currentUserService) {
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @ModelAttribute("unreadNotificationCount")
    public long unreadNotificationCount() {
        return currentUserService.getCurrentUser()
                .map(user -> notificationService.getUnreadCount(user.getId()))
                .orElse(0L);
    }
}
