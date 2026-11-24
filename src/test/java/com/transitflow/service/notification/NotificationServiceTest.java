package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Notification;
import com.transitflow.domain.model.Passenger;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.repository.PassengerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class NotificationServiceTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PassengerRepository passengerRepository;

    private Passenger passenger1;
    private Passenger passenger2;

    @BeforeEach
    void setUp() {
        passenger1 = passengerRepository.findByEmail("notif.p1@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Notif P1", "notif.p1@example.com", "$2a$10$encPassword", "PC-NOTIF-1", "+919100000101")));

        passenger2 = passengerRepository.findByEmail("notif.p2@example.com")
                .orElseGet(() -> passengerRepository.save(new Passenger("Notif P2", "notif.p2@example.com", "$2a$10$encPassword", "PC-NOTIF-2", "+919100000102")));
    }

    @Test
    @DisplayName("Notifications: delivery, unread count tracking, and marking as read")
    void testNotificationLifecycle() {
        notificationService.sendNotification(passenger1.getId(), "Test Title", "Test Message", NotificationType.SYSTEM);

        long unread = notificationService.getUnreadCount(passenger1.getId());
        assertThat(unread).isGreaterThanOrEqualTo(1);

        List<Notification> list = notificationService.getUserNotifications(passenger1.getId());
        assertThat(list).isNotEmpty();

        Notification n = list.get(0);
        notificationService.markAsRead(n.getId(), passenger1.getId());

        List<Notification> updatedList = notificationService.getUserNotifications(passenger1.getId());
        assertThat(updatedList.get(0).isRead()).isTrue();
    }

    @Test
    @DisplayName("Security: user cannot mark another user's notification as read")
    void testNotificationOwnershipSecurity() {
        Notification n = notificationService.sendNotification(passenger1.getId(), "Secret", "For P1 only", NotificationType.SYSTEM);

        assertThatThrownBy(() -> notificationService.markAsRead(n.getId(), passenger2.getId()))
                .isInstanceOf(AccessDeniedToResourceException.class);
    }
}
