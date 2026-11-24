package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.enums.Role;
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

import java.util.Collections;
import java.util.List;

/**
 * In-app and multi-channel notification delivery and status tracking per PRD §6.12.
 */
@Service
@Transactional
public class DefaultNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(DefaultNotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final List<NotificationChannel> channels;

    public DefaultNotificationService(NotificationRepository notificationRepository,
                                      UserRepository userRepository,
                                      List<NotificationChannel> channels) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.channels = channels != null ? channels : Collections.emptyList();
    }

    @Override
    public Notification sendNotification(Long userId, String title, String message, NotificationType type) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        Notification notification = new Notification(user, title, message, type);

        // Polymorphic fan-out over all configured notification channels
        for (NotificationChannel channel : channels) {
            if (channel.supports(type)) {
                try {
                    channel.send(notification);
                } catch (Exception ex) {
                    log.error("Channel {} failed to deliver notification for user {}: {}",
                            channel.getClass().getSimpleName(), userId, ex.getMessage());
                }
            }
        }

        return notification;
    }

    @Override
    public void broadcast(String title, String message, String audience) {
        List<User> targetUsers;
        if ("ALL_PASSENGERS".equalsIgnoreCase(audience)) {
            targetUsers = userRepository.findByRole(Role.PASSENGER);
        } else if ("ALL_DRIVERS".equalsIgnoreCase(audience)) {
            targetUsers = userRepository.findByRole(Role.DRIVER);
        } else {
            targetUsers = userRepository.findByActiveTrue();
        }

        log.info("Broadcasting announcement '{}' to {} users (Audience: {})", title, targetUsers.size(), audience);
        for (User user : targetUsers) {
            try {
                sendNotification(user.getId(), title, message, NotificationType.ADMIN_ANNOUNCEMENT);
            } catch (Exception ex) {
                log.warn("Failed to deliver broadcast to user {}: {}", user.getId(), ex.getMessage());
            }
        }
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
