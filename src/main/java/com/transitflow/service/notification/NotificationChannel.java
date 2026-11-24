package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.Notification;

/**
 * Polymorphic notification delivery channel per PRD §6.12 and Phase 7.
 */
public interface NotificationChannel {

    /**
     * Determines whether this channel delivers notifications of the specified type.
     */
    boolean supports(NotificationType type);

    /**
     * Sends the notification through this communication channel.
     */
    void send(Notification notification);
}
