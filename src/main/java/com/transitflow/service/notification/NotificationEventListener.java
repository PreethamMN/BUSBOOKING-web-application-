package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.event.BookingCancelledEvent;
import com.transitflow.event.BookingConfirmedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Observer pattern event listener handling asynchronous domain event dispatch per PRD §6.12.
 */
@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationService notificationService;

    public NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        log.info("Processing BookingConfirmedEvent for booking {}", event.reference());
        notificationService.sendNotification(
                event.passengerUserId(),
                "Booking Confirmed",
                "Your booking (Ref: " + event.reference() + ") has been successfully confirmed. Have a safe journey!",
                NotificationType.BOOKING_CONFIRMED
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingCancelled(BookingCancelledEvent event) {
        log.info("Processing BookingCancelledEvent for booking {}", event.reference());
        notificationService.sendNotification(
                event.passengerId(),
                "Booking Cancelled",
                "Your booking (Ref: " + event.reference() + ") has been cancelled. Refund of ₹" + event.refundAmount() + " is pending processing.",
                NotificationType.BOOKING_CANCELLED
        );
    }
}
