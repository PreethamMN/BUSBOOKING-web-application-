package com.transitflow.service.notification;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.*;
import com.transitflow.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DepartureReminderJobTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private NotificationService notificationService;

    private AppProperties appProperties;
    private Clock fixedClock;
    private DepartureReminderJob reminderJob;
    private Booking booking;

    @BeforeEach
    void setUp() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        Instant instant = Instant.parse("2026-12-01T06:00:00Z");
        fixedClock = Clock.fixed(instant, zone);

        appProperties = new AppProperties(
                "Asia/Kolkata",
                new AppProperties.BookingProperties(10, 6),
                new AppProperties.TripProperties(30, 30),
                new AppProperties.ReminderProperties(3),
                new AppProperties.TrackingProperties(false, 10),
                new AppProperties.PaymentProperties("simulated")
        );

        reminderJob = new DepartureReminderJob(bookingRepository, notificationService, appProperties, fixedClock);

        Passenger passenger = new Passenger("Remind Me", "remind@test.com", "pass", "PSG-REM-1", "+919800000001");
        ReflectionTestUtils.setField(passenger, "id", 404L);

        Route route = new Route("BLR-MYS", "Bangalore", "Mysore", new BigDecimal("145.00"), 180);
        Bus bus = new Bus("KA-01-F-7777", BusCategory.AC, 40, 4, "AC");
        Driver driver = new Driver("Dave Driver", "dave@test.com", "pass", "+919800000002", "DL-777", LocalDate.now().plusYears(1));

        // Departure is in 2 hours (within the 3 hour window)
        LocalDateTime now = LocalDateTime.now(fixedClock);
        LocalDateTime departureAt = now.plusHours(2);
        Trip trip = new Trip(null, route, bus, driver, departureAt.toLocalDate(), departureAt, departureAt.plusMinutes(180));

        booking = new Booking("TF-REMIND1", passenger, trip, new BigDecimal("350.00"), null);
        booking.confirm();
        ReflectionTestUtils.setField(booking, "id", 999L);
    }

    @Test
    @DisplayName("DepartureReminderJob: sends reminder at most once for confirmed bookings departing within lead time")
    void testReminderSentAtMostOnce() {
        LocalDateTime now = LocalDateTime.now(fixedClock);
        LocalDateTime windowEnd = now.plusHours(3);

        List<Booking> eligibleList = new ArrayList<>(List.of(booking));
        when(bookingRepository.findBookingsNeedingReminder(BookingStatus.CONFIRMED, now, windowEnd))
                .thenReturn(eligibleList);

        // Run 1: Sends reminder
        int count1 = reminderJob.sendDepartureReminders();

        assertThat(count1).isEqualTo(1);
        assertThat(booking.isReminderSent()).isTrue();
        verify(notificationService, times(1)).sendNotification(
                eq(404L), contains("Departure in 3 Hours"), anyString(), eq(NotificationType.DEPARTURE_REMINDER)
        );
        verify(bookingRepository, times(1)).save(booking);

        // Run 2: Eligible query returns empty because reminderSent is true in the database
        when(bookingRepository.findBookingsNeedingReminder(BookingStatus.CONFIRMED, now, windowEnd))
                .thenReturn(Collections.emptyList());

        int count2 = reminderJob.sendDepartureReminders();
        assertThat(count2).isEqualTo(0);

        // Verify notification service was not called again
        verify(notificationService, times(1)).sendNotification(any(), any(), any(), any());
    }
}
