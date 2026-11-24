package com.transitflow.web;

import com.transitflow.domain.enums.ComplaintCategory;
import com.transitflow.domain.model.Complaint;
import com.transitflow.domain.model.Passenger;
import com.transitflow.dto.ComplaintForm;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.repository.PassengerRepository;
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
 * Web controller for passengers to lodge complaints, view grievance history, and read admin responses per PRD §6.14.
 */
@Controller
@RequestMapping("/passenger/complaints")
@PreAuthorize("hasRole('PASSENGER')")
public class PassengerComplaintController {

    private final ComplaintService complaintService;
    private final CurrentUserService currentUserService;
    private final PassengerRepository passengerRepository;

    public PassengerComplaintController(ComplaintService complaintService,
                                        CurrentUserService currentUserService,
                                        PassengerRepository passengerRepository) {
        this.complaintService = complaintService;
        this.currentUserService = currentUserService;
        this.passengerRepository = passengerRepository;
    }

    private Passenger getRequiredPassenger() {
        Long userId = currentUserService.getRequiredCurrentUserId();
        return passengerRepository.findById(userId)
                .orElseThrow(() -> new AccessDeniedToResourceException("Passenger profile not found for user ID: " + userId));
    }

    @GetMapping
    public String listComplaints(@RequestParam(name = "bookingRef", required = false) String bookingRef,
                                 Model model) {
        Passenger passenger = getRequiredPassenger();
        List<Complaint> complaints = complaintService.getComplaintsForPassenger(passenger.getId());

        model.addAttribute("complaints", complaints);
        model.addAttribute("complaintForm", new ComplaintForm(bookingRef, ComplaintCategory.DELAY, "", ""));
        model.addAttribute("categories", ComplaintCategory.values());
        return "passenger/complaints";
    }

    @PostMapping
    public String submitComplaint(@Valid @ModelAttribute("complaintForm") ComplaintForm form,
                                  BindingResult br,
                                  Model model,
                                  RedirectAttributes ra) {
        Passenger passenger = getRequiredPassenger();

        if (br.hasErrors()) {
            List<Complaint> complaints = complaintService.getComplaintsForPassenger(passenger.getId());
            model.addAttribute("complaints", complaints);
            model.addAttribute("categories", ComplaintCategory.values());
            return "passenger/complaints";
        }

        try {
            Complaint saved = complaintService.submitComplaint(
                    passenger.getId(),
                    form.bookingReference(),
                    form.category(),
                    form.title(),
                    form.description()
            );
            ra.addFlashAttribute("successMessage", "Complaint #" + saved.getId() + " submitted successfully. Our team will review it shortly.");
            return "redirect:/passenger/complaints/" + saved.getId();
        } catch (Exception ex) {
            List<Complaint> complaints = complaintService.getComplaintsForPassenger(passenger.getId());
            model.addAttribute("complaints", complaints);
            model.addAttribute("categories", ComplaintCategory.values());
            model.addAttribute("errorMessage", ex.getMessage());
            return "passenger/complaints";
        }
    }

    @GetMapping("/{id}")
    public String viewComplaintDetails(@PathVariable Long id, Model model) {
        Passenger passenger = getRequiredPassenger();
        Complaint complaint = complaintService.getRequiredComplaintForPassenger(id, passenger.getId());

        model.addAttribute("complaint", complaint);
        return "passenger/complaint-detail";
    }
}
