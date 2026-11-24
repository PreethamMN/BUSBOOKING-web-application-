package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.Notification;
import com.transitflow.domain.model.User;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.NotificationRepository;
import com.transitflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * In-app notification delivery and status tracking per PRD §6.12.
 */
@Service
@Transactional
public class DefaultNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(DefaultNotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public DefaultNotificationService(NotificationRepository notificationRepository,
                                      UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Notification sendNotification(Long userId, String title, String message, NotificationType type) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        Notification notification = new Notification(user, title, message, type);
        Notification saved = notificationRepository.save(notification);
        log.info("Sent in-app notification to user {} (Title: {})", userId, title);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));

        if (!notification.getUser().getId().equals(userId)) {
            throw new AccessDeniedToResourceException("Access denied: You do not own notification " + notificationId);
        }

        notification.markAsRead();
        notificationRepository.save(notification);
    }

    @Override
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsReadForUser(userId);
    }
}
