package com.transitflow.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;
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
        @DefaultValue("http://localhost:8080") String baseUrl,
        @Valid BookingProperties booking,
        @Valid TripProperties trips,
        @Valid ReminderProperties reminders,
        @Valid TrackingProperties tracking,
        @Valid PaymentProperties payment
) {
    @ConstructorBinding
    public AppProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:8080";
        }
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

    public AppProperties(String zone,
                         BookingProperties booking,
                         TripProperties trips,
                         ReminderProperties reminders,
                         TrackingProperties tracking,
                         PaymentProperties payment) {
        this(zone, "http://localhost:8080", booking, trips, reminders, tracking, payment);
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
