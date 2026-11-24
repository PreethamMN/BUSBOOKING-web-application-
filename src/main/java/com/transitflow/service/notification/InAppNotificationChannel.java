package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.Notification;
import com.transitflow.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * In-app notification channel that persists notification records in the relational database.
 */
@Component
@Order(1)
public class InAppNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(InAppNotificationChannel.class);

    private final NotificationRepository notificationRepository;

    public InAppNotificationChannel(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public boolean supports(NotificationType type) {
        return true;
    }

    @Override
    public void send(Notification notification) {
        if (notification.getId() == null) {
            notificationRepository.save(notification);
        }
        log.info("Persisted in-app notification for user {} (Title: {})",
                notification.getUser().getId(), notification.getTitle());
    }
}
