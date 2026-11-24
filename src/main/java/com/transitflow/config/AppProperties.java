package com.transitflow.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

/**
 * Type-safe configuration properties for TransitFlow.
 * Maps the transitflow.* hierarchy defined in PRD §16.
 */
@ConfigurationProperties(prefix = "transitflow")
@Validated
public record AppProperties(
        @DefaultValue("Asia/Kolkata") String zone,
        @Valid BookingProperties booking,
        @Valid TripProperties trips,
        @Valid ReminderProperties reminders,
        @Valid TrackingProperties tracking,
        @Valid PaymentProperties payment
) {
    public AppProperties {
        if (booking == null) {
            booking = new BookingProperties(10, 6);
        }
        if (trips == null) {
            trips = new TripProperties(30, 30);
        }
        if (reminders == null) {
            reminders = new ReminderProperties(3);
        }
        if (tracking == null) {
            tracking = new TrackingProperties(false, 10);
        }
        if (payment == null) {
            payment = new PaymentProperties("simulated");
        }
    }

    public ZoneId zoneId() {
        return ZoneId.of(zone != null ? zone : "Asia/Kolkata");
    }

    public record BookingProperties(
            @Min(1) @DefaultValue("10") int holdMinutes,
            @Min(1) @DefaultValue("6") int maxSeatsPerBooking
    ) {}

    public record TripProperties(
            @Min(1) @DefaultValue("30") int generateDaysAhead,
            @Min(0) @DefaultValue("30") int turnaroundBufferMinutes
    ) {}

    public record ReminderProperties(
            @Min(1) @DefaultValue("3") int departureLeadHours
    ) {}

    public record TrackingProperties(
            @DefaultValue("false") boolean simulatorEnabled,
            @Min(1) @DefaultValue("10") int delayThresholdMinutes
    ) {}

    public record PaymentProperties(
            @NotBlank @DefaultValue("simulated") String gateway
    ) {}
}
