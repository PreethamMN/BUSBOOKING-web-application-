package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Notification;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.User;
import com.transitflow.repository.NotificationRepository;
import com.transitflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class NotificationChannelTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationChannel channelA;

    @Mock
    private NotificationChannel channelB;

    private DefaultNotificationService notificationService;
    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new Passenger("Test User", "test@example.com", "pass", "PSG-TEST-1", "+919999999999");
        notificationService = new DefaultNotificationService(
                notificationRepository,
                userRepository,
                List.of(channelA, channelB)
        );
    }

    @Test
    @DisplayName("NotificationService: polymorphically fans out only to channels that support the notification type")
    void testPolymorphicFanOut() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(channelA.supports(NotificationType.BOOKING_CONFIRMED)).thenReturn(true);
        when(channelB.supports(NotificationType.BOOKING_CONFIRMED)).thenReturn(false);

        Notification result = notificationService.sendNotification(
                10L,
                "Booking Confirmed",
                "Your booking TF-123 is confirmed",
                NotificationType.BOOKING_CONFIRMED
        );

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Booking Confirmed");

        // Verify channel A received notification
        verify(channelA, times(1)).send(any(Notification.class));
        // Verify channel B was never invoked because supports() returned false
        verify(channelB, never()).send(any(Notification.class));
    }

    @Test
    @DisplayName("NotificationService: broadcast dispatches to all users matching the audience")
    void testBroadcastToAudience() {
        User p1 = new Passenger("P1", "p1@test.com", "pass", "PSG-1", "+919999999991");
        org.springframework.test.util.ReflectionTestUtils.setField(p1, "id", 1L);
        User p2 = new Passenger("P2", "p2@test.com", "pass", "PSG-2", "+919999999992");
        org.springframework.test.util.ReflectionTestUtils.setField(p2, "id", 2L);

        when(userRepository.findByRole(Role.PASSENGER)).thenReturn(List.of(p1, p2));
        when(userRepository.findById(any())).thenAnswer(invocation -> {
            Long id = invocation.getArgument(0);
            return Optional.of(id.equals(1L) ? p1 : p2);
        });
        when(channelA.supports(NotificationType.ADMIN_ANNOUNCEMENT)).thenReturn(true);

        notificationService.broadcast("Monsoon Alert", "Routes may experience slight delays", "ALL_PASSENGERS");

        verify(channelA, times(2)).send(any(Notification.class));
    }
}
