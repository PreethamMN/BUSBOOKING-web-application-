package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.Notification;

import java.util.List;

public interface NotificationService {

    Notification sendNotification(Long userId, String title, String message, NotificationType type);

    long getUnreadCount(Long userId);

    List<Notification> getUserNotifications(Long userId);

    void markAsRead(Long notificationId, Long userId);

    void markAllAsRead(Long userId);

    /**
     * Broadcasts an administrative announcement to a target user group (ALL_PASSENGERS, ALL_DRIVERS, ALL_USERS).
     */
    void broadcast(String title, String message, String audience);
}
