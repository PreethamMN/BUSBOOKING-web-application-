package com.transitflow.service.report;

import com.transitflow.domain.enums.ReportType;

/**
 * Service orchestrating report generation and CSV export across all business domains per PRD §6.13.
 */
public interface ReportService {

    ReportResult<?> generateReport(ReportType type, ReportFilter filter);

    String exportCsv(ReportType type, ReportFilter filter);

    AbstractReportGenerator<?> getGenerator(ReportType type);
}
