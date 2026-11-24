package com.transitflow.service.notification;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.event.BookingCancelledEvent;
import com.transitflow.event.BookingConfirmedEvent;
import com.transitflow.event.DriverAssignedEvent;
import com.transitflow.event.PaymentFailedEvent;
import com.transitflow.event.RefundProcessedEvent;
import com.transitflow.event.TripDelayedEvent;
import com.transitflow.event.TripStatusChangedEvent;
import com.transitflow.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * Observer pattern event listener handling asynchronous domain event dispatch per PRD §6.12.
 */
@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationService notificationService;
    private final BookingRepository bookingRepository;

    public NotificationEventListener(NotificationService notificationService,
                                     BookingRepository bookingRepository) {
        this.notificationService = notificationService;
        this.bookingRepository = bookingRepository;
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

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentFailed(PaymentFailedEvent event) {
        log.info("Processing PaymentFailedEvent for booking {}", event.reference());
        notificationService.sendNotification(
                event.passengerUserId(),
                "Payment Failed",
                "Payment for booking " + event.reference() + " was unsuccessful: " + event.reason() + ". You can retry payment before the seat hold expires.",
                NotificationType.PAYMENT_FAILED
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRefundProcessed(RefundProcessedEvent event) {
        log.info("Processing RefundProcessedEvent for booking {}", event.reference());
        notificationService.sendNotification(
                event.passengerUserId(),
                "Refund Processed",
                "Refund of ₹" + event.refundAmount() + " for booking " + event.reference() + " has been processed successfully.",
                NotificationType.REFUND_PROCESSED
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDriverAssigned(DriverAssignedEvent event) {
        log.info("Processing DriverAssignedEvent for driver {}", event.driverUserId());
        notificationService.sendNotification(
                event.driverUserId(),
                "Trip Assignment",
                "You have been assigned to trip on route " + event.routeCode() + " scheduled for " + event.departureAt() + ".",
                NotificationType.DRIVER_ASSIGNED
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTripStatusChanged(TripStatusChangedEvent event) {
        log.info("Processing TripStatusChangedEvent for trip {}: {} -> {}", event.tripId(), event.oldStatus(), event.newStatus());
        if (event.newStatus() == TripStatus.DELAYED || event.newStatus() == TripStatus.CANCELLED) {
            List<Booking> confirmedBookings = bookingRepository.findByTripIdAndStatus(event.tripId(), BookingStatus.CONFIRMED);
            NotificationType type = event.newStatus() == TripStatus.CANCELLED ? NotificationType.TRIP_CANCELLED : NotificationType.TRIP_DELAYED;
            String title = event.newStatus() == TripStatus.CANCELLED ? "Trip Cancelled" : "Trip Delayed";
            String msg = event.newStatus() == TripStatus.CANCELLED
                    ? "Trip on route " + event.routeCode() + " has been cancelled. A full refund has been initiated."
                    : "Trip on route " + event.routeCode() + " has experienced an operational delay. Please monitor your journey status.";

            for (Booking booking : confirmedBookings) {
                try {
                    notificationService.sendNotification(booking.getPassenger().getId(), title, msg, type);
                } catch (Exception ex) {
                    log.warn("Failed to notify passenger for trip {}: {}", event.tripId(), ex.getMessage());
                }
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTripDelayed(TripDelayedEvent event) {
        log.info("Processing TripDelayedEvent for trip {}: {} mins delayed", event.tripId(), event.delayMinutes());
        List<Booking> confirmedBookings = bookingRepository.findByTripIdAndStatus(event.tripId(), BookingStatus.CONFIRMED);
        String title = "Trip Delay Alert: " + event.routeCode();
        String msg = "Your bus on route " + event.routeName() + " is running approximately "
                + event.delayMinutes() + " minutes delayed. Updated estimated arrival: "
                + (event.newEstimatedArrival() != null ? event.newEstimatedArrival().toString() : "TBD") + ".";

        for (Booking booking : confirmedBookings) {
            try {
                notificationService.sendNotification(booking.getPassenger().getId(), title, msg, NotificationType.TRIP_DELAYED);
            } catch (Exception ex) {
                log.warn("Failed to notify passenger for trip {}: {}", event.tripId(), ex.getMessage());
            }
        }
    }
}
