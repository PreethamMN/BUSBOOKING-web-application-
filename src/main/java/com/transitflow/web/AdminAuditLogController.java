package com.transitflow.web;

import com.transitflow.domain.model.AuditLog;
import com.transitflow.service.report.AuditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

/**
 * Super Administrator controller for inspecting audit trails and administrative mutations per PRD §15.
 */
@Controller
@RequestMapping("/admin/audit-logs")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminAuditLogController {

    private final AuditService auditService;

    public AdminAuditLogController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public String viewAuditLogs(@RequestParam(name = "actorUserId", required = false) Long actorUserId,
                                @RequestParam(name = "entityType", required = false) String entityType,
                                @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                                Model model) {
        List<AuditLog> auditLogs = auditService.listFiltered(actorUserId, entityType, startDate, endDate);

        model.addAttribute("auditLogs", auditLogs);
        model.addAttribute("selectedActor", actorUserId);
        model.addAttribute("selectedEntity", entityType);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        return "admin/audit-logs";
    }
}
