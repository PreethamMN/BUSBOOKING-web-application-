package com.transitflow.web;

import com.transitflow.domain.enums.ReportType;
import com.transitflow.service.report.ReportFilter;
import com.transitflow.service.report.ReportResult;
import com.transitflow.service.report.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Controller exposing operational reports and RFC 4180 CSV export per PRD §6.13.
 */
@Controller
@RequestMapping("/admin/reports")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
public class AdminReportController {

    private final ReportService reportService;
    private final Clock clock;

    public AdminReportController(ReportService reportService, Clock clock) {
        this.reportService = Objects.requireNonNull(reportService, "ReportService cannot be null");
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    @GetMapping
    public String viewReports(
            @RequestParam(name = "type", required = false) ReportType type,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model
    ) {
        LocalDate today = LocalDate.now(clock);
        LocalDate effectiveStart = startDate != null ? startDate : today.minusDays(30);
        LocalDate effectiveEnd = endDate != null ? endDate : today;
        ReportType effectiveType = type != null ? type : ReportType.DAILY_BOOKINGS;

        ReportFilter filter = new ReportFilter(effectiveStart, effectiveEnd);
        ReportResult<?> result = reportService.generateReport(effectiveType, filter);

        model.addAttribute("reportTypes", ReportType.values());
        model.addAttribute("selectedType", effectiveType);
        model.addAttribute("startDate", effectiveStart);
        model.addAttribute("endDate", effectiveEnd);
        model.addAttribute("result", result);

        return "admin/reports";
    }

    @GetMapping("/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(name = "type", required = false) ReportType type,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        LocalDate today = LocalDate.now(clock);
        LocalDate effectiveStart = startDate != null ? startDate : today.minusDays(30);
        LocalDate effectiveEnd = endDate != null ? endDate : today;
        ReportType effectiveType = type != null ? type : ReportType.DAILY_BOOKINGS;

        ReportFilter filter = new ReportFilter(effectiveStart, effectiveEnd);
        String csvContent = reportService.exportCsv(effectiveType, filter);
        byte[] csvBytes = csvContent.getBytes(StandardCharsets.UTF_8);

        String filename = "transitflow-" + effectiveType.name().toLowerCase() + "-report.csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }
}
