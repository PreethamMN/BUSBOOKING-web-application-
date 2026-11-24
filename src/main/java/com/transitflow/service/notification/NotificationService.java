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
}
