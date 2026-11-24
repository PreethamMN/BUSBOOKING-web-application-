package com.transitflow.service.report;

import java.time.LocalDate;

/**
 * Filter parameters applied to operational report queries per PRD §6.13.
 */
public record ReportFilter(
        LocalDate startDate,
        LocalDate endDate,
        Long routeId,
        Long busId
) {
    public ReportFilter(LocalDate startDate, LocalDate endDate) {
        this(startDate, endDate, null, null);
    }
}
