package com.transitflow.service.transport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled cron job and dev startup trigger for trip generation.
 */
@Component
public class TripGenerationJob {

    private static final Logger log = LoggerFactory.getLogger(TripGenerationJob.class);

    private final TripGenerationService tripGenerationService;

    public TripGenerationJob(TripGenerationService tripGenerationService) {
        this.tripGenerationService = tripGenerationService;
    }

    /**
     * Daily execution at 01:00 AM.
     */
    @Scheduled(cron = "${transitflow.trips.cron:0 0 1 * * ?}")
    public void runDailyTripGeneration() {
        log.info("Starting scheduled daily trip generation job...");
        TripGenerationService.GenerationSummary summary = tripGenerationService.generateTrips(null);
        log.info("Scheduled trip generation complete: {} generated, {} warnings",
                summary.generatedCount(), summary.warnings().size());
    }

    /**
     * Dev profile startup trigger to ensure trips are readily available for testing.
     */
    @Profile({"dev", "default"})
    @EventListener(ApplicationReadyEvent.class)
    public void onStartupDevTrigger() {
        log.info("Running dev startup trip generation...");
        try {
            TripGenerationService.GenerationSummary summary = tripGenerationService.generateTrips(null);
            log.info("Startup trip generation complete: {} generated", summary.generatedCount());
        } catch (Exception ex) {
            log.warn("Dev startup trip generation warning: {}", ex.getMessage());
        }
    }
}
