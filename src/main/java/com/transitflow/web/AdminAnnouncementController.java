package com.transitflow.web;

import com.transitflow.dto.AnnouncementForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.notification.NotificationService;
import com.transitflow.service.report.AuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller allowing administrators to broadcast service updates and announcements
 * to passengers and drivers via in-app alerts and email per PRD §6.12 and Phase 7.
 */
@Controller
@RequestMapping("/admin/announcements")
@PreAuthorize("hasAnyRole('TRANSPORT_ADMIN', 'SUPER_ADMIN')")
public class AdminAnnouncementController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;

    public AdminAnnouncementController(NotificationService notificationService,
                                       CurrentUserService currentUserService,
                                       AuditService auditService) {
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
    }

    @GetMapping
    public String showAnnouncementsPage(Model model) {
        model.addAttribute("announcementForm", new AnnouncementForm("", "", "ALL_PASSENGERS"));
        return "admin/announcements";
    }

    @PostMapping
    public String broadcastAnnouncement(@Valid @ModelAttribute("announcementForm") AnnouncementForm form,
                                        BindingResult br,
                                        Model model,
                                        RedirectAttributes ra) {
        Long adminUserId = currentUserService.getRequiredCurrentUserId();

        if (br.hasErrors()) {
            return "admin/announcements";
        }

        try {
            notificationService.broadcast(form.title(), form.message(), form.audience());
            auditService.record(adminUserId, "BROADCAST_ANNOUNCEMENT", "Notification", null,
                    "Broadcasted announcement '" + form.title() + "' to audience: " + form.audience());
            ra.addFlashAttribute("successMessage", "Announcement '" + form.title() + "' broadcast successfully to " + form.audience() + ".");
            return "redirect:/admin/announcements";
        } catch (Exception ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "admin/announcements";
        }
    }
}
