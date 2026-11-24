package com.transitflow.service.report;

import com.transitflow.dto.DashboardMetrics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class DashboardServiceTest {

    @Autowired
    private DashboardService dashboardService;

    @Test
    @DisplayName("Dashboard metrics: returns aggregated statistics for passengers, buses, revenue, and routes")
    void testDashboardMetricsCalculation() {
        DashboardMetrics metrics = dashboardService.getMetrics();

        assertThat(metrics).isNotNull();
        assertThat(metrics.totalRoutes()).isGreaterThanOrEqualTo(0);
        assertThat(metrics.totalBuses()).isGreaterThanOrEqualTo(0);
        assertThat(metrics.operationalBuses()).isGreaterThanOrEqualTo(0);
        assertThat(metrics.activeDrivers()).isGreaterThanOrEqualTo(0);
        assertThat(metrics.totalPassengers()).isGreaterThanOrEqualTo(0);
        assertThat(metrics.revenueToday()).isNotNull();
        assertThat(metrics.revenueThisMonth()).isNotNull();
        assertThat(metrics.seatOccupancyPercentage()).isGreaterThanOrEqualTo(0.0);
        assertThat(metrics.top5Routes()).isNotNull();
    }
}
