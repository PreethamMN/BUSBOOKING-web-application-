package com.transitflow.service.notification;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.Booking;
import com.transitflow.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Hourly scheduled job sending departure reminders for confirmed bookings
 * departing within the configured lead hours per PRD §6.12 and §16.
 */
@Component
public class DepartureReminderJob {

    private static final Logger log = LoggerFactory.getLogger(DepartureReminderJob.class);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;
    private final AppProperties appProperties;
    private final Clock clock;

    public DepartureReminderJob(BookingRepository bookingRepository,
                                NotificationService notificationService,
                                AppProperties appProperties,
                                Clock clock) {
        this.bookingRepository = bookingRepository;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    @Scheduled(cron = "${transitflow.reminders.cron:0 0 * * * *}")
    @Transactional
    public int sendDepartureReminders() {
        LocalDateTime now = LocalDateTime.now(clock);
        int leadHours = appProperties.reminders().departureLeadHours();
        LocalDateTime windowEnd = now.plusHours(leadHours);

        List<Booking> eligibleBookings = bookingRepository.findBookingsNeedingReminder(
                BookingStatus.CONFIRMED, now, windowEnd
        );

        if (eligibleBookings.isEmpty()) {
            log.debug("No bookings require departure reminder at {}", now);
            return 0;
        }

        log.info("Found {} bookings eligible for departure reminder (Departing between {} and {})",
                eligibleBookings.size(), now, windowEnd);

        int sentCount = 0;
        for (Booking booking : eligibleBookings) {
            booking.markReminderSent();
            bookingRepository.save(booking);

            String depTimeStr = booking.getTrip().getDepartureAt().format(TIME_FORMAT);
            String title = "Journey Reminder: Departure in " + leadHours + " Hours";
            String message = "Your journey from " + booking.getTrip().getRoute().getSource() +
                    " to " + booking.getTrip().getRoute().getDestination() +
                    " (Booking Ref: " + booking.getReference() +
                    ") is scheduled to depart at " + depTimeStr +
                    ". Please arrive at the boarding point 15 minutes before departure.";

            try {
                notificationService.sendNotification(
                        booking.getPassenger().getId(),
                        title,
                        message,
                        NotificationType.DEPARTURE_REMINDER
                );
                sentCount++;
            } catch (Exception ex) {
                log.error("Failed to dispatch departure reminder for booking {}: {}",
                        booking.getReference(), ex.getMessage());
            }
        }

        log.info("Dispatched {} departure reminders", sentCount);
        return sentCount;
    }
}
