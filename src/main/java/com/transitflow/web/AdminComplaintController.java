package com.transitflow.web;

import com.transitflow.domain.enums.ComplaintCategory;
import com.transitflow.domain.enums.ComplaintStatus;
import com.transitflow.domain.model.Complaint;
import com.transitflow.dto.ComplaintResponseForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.feedback.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller for administrators to manage customer complaints, post resolution responses,
 * and track grievance lifecycles per PRD §6.14.
 */
@Controller
@RequestMapping("/admin/complaints")
@PreAuthorize("hasAnyRole('TRANSPORT_ADMIN', 'SUPER_ADMIN')")
public class AdminComplaintController {

    private final ComplaintService complaintService;
    private final CurrentUserService currentUserService;

    public AdminComplaintController(ComplaintService complaintService,
                                   CurrentUserService currentUserService) {
        this.complaintService = complaintService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listComplaints(@RequestParam(name = "status", required = false) ComplaintStatus status,
                                 @RequestParam(name = "category", required = false) ComplaintCategory category,
                                 Model model) {
        List<Complaint> complaints = complaintService.listComplaints(status, category);

        model.addAttribute("complaints", complaints);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("categories", ComplaintCategory.values());
        return "admin/complaints";
    }

    @GetMapping("/{id}")
    public String viewComplaint(@PathVariable Long id, Model model) {
        Complaint complaint = complaintService.getRequiredComplaint(id);

        model.addAttribute("complaint", complaint);
        model.addAttribute("responseForm", new ComplaintResponseForm("", complaint.getStatus()));
        model.addAttribute("statuses", ComplaintStatus.values());
        return "admin/complaint-detail";
    }

    @PostMapping("/{id}/respond")
    public String respondToComplaint(@PathVariable Long id,
                                     @Valid @ModelAttribute("responseForm") ComplaintResponseForm form,
                                     BindingResult br,
                                     Model model,
                                     RedirectAttributes ra) {
        Long adminUserId = currentUserService.getRequiredCurrentUserId();

        if (br.hasErrors()) {
            Complaint complaint = complaintService.getRequiredComplaint(id);
            model.addAttribute("complaint", complaint);
            model.addAttribute("statuses", ComplaintStatus.values());
            return "admin/complaint-detail";
        }

        try {
            complaintService.respondToComplaint(id, adminUserId, form.message(), form.status());
            ra.addFlashAttribute("successMessage", "Response posted and complaint updated successfully.");
            return "redirect:/admin/complaints/" + id;
        } catch (Exception ex) {
            Complaint complaint = complaintService.getRequiredComplaint(id);
            model.addAttribute("complaint", complaint);
            model.addAttribute("statuses", ComplaintStatus.values());
            model.addAttribute("errorMessage", ex.getMessage());
            return "admin/complaint-detail";
        }
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam("status") ComplaintStatus newStatus,
                               RedirectAttributes ra) {
        Long adminUserId = currentUserService.getRequiredCurrentUserId();
        try {
            complaintService.updateStatus(id, newStatus, adminUserId);
            ra.addFlashAttribute("successMessage", "Complaint #" + id + " status updated to " + newStatus);
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/complaints/" + id;
    }
}
