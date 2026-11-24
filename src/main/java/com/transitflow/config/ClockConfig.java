package com.transitflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Provides an application-wide Clock bean configured with the configured timezone.
 * All time-dependent services inject this Clock to ensure deterministic testing.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(AppProperties appProperties) {
        return Clock.system(appProperties.zoneId());
    }
}
