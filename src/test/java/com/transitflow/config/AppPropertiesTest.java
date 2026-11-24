package com.transitflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AppPropertiesTest {

    @Autowired
    private AppProperties appProperties;

    @Test
    void shouldBindDefaultProperties() {
        assertThat(appProperties).isNotNull();
        assertThat(appProperties.zone()).isEqualTo("Asia/Kolkata");
        assertThat(appProperties.zoneId()).isEqualTo(ZoneId.of("Asia/Kolkata"));

        assertThat(appProperties.booking()).isNotNull();
        assertThat(appProperties.booking().holdMinutes()).isEqualTo(10);
        assertThat(appProperties.booking().maxSeatsPerBooking()).isEqualTo(6);

        assertThat(appProperties.trips()).isNotNull();
        assertThat(appProperties.trips().generateDaysAhead()).isEqualTo(30);
        assertThat(appProperties.trips().turnaroundBufferMinutes()).isEqualTo(30);

        assertThat(appProperties.reminders()).isNotNull();
        assertThat(appProperties.reminders().departureLeadHours()).isEqualTo(3);

        assertThat(appProperties.tracking()).isNotNull();
        assertThat(appProperties.tracking().simulatorEnabled()).isFalse();
        assertThat(appProperties.tracking().delayThresholdMinutes()).isEqualTo(10);

        assertThat(appProperties.payment()).isNotNull();
        assertThat(appProperties.payment().gateway()).isEqualTo("simulated");
    }
}
