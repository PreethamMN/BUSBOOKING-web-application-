package com.transitflow.web;

import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Feedback;
import com.transitflow.domain.model.Passenger;
import com.transitflow.dto.FeedbackForm;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.booking.BookingService;
import com.transitflow.service.feedback.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * Controller for passenger journey ratings and feedback per PRD §6.14.
 */
@Controller
@RequestMapping("/passenger/bookings/{reference}/feedback")
@PreAuthorize("hasRole('PASSENGER')")
public class PassengerFeedbackController {

    private final BookingService bookingService;
    private final FeedbackService feedbackService;
    private final CurrentUserService currentUserService;
    private final PassengerRepository passengerRepository;

    public PassengerFeedbackController(BookingService bookingService,
                                       FeedbackService feedbackService,
                                       CurrentUserService currentUserService,
                                       PassengerRepository passengerRepository) {
        this.bookingService = bookingService;
        this.feedbackService = feedbackService;
        this.currentUserService = currentUserService;
        this.passengerRepository = passengerRepository;
    }

    private Passenger getRequiredPassenger() {
        Long userId = currentUserService.getRequiredCurrentUserId();
        return passengerRepository.findById(userId)
                .orElseThrow(() -> new AccessDeniedToResourceException("Passenger profile not found for user ID: " + userId));
    }

    @GetMapping
    public String showFeedbackPage(@PathVariable String reference, Model model) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());

        Optional<Feedback> existingFeedback = feedbackService.getFeedbackForBooking(reference);

        model.addAttribute("booking", booking);
        if (existingFeedback.isPresent()) {
            model.addAttribute("feedback", existingFeedback.get());
            return "passenger/feedback-view";
        }

        model.addAttribute("feedbackForm", new FeedbackForm(5, ""));
        return "passenger/feedback-form";
    }

    @PostMapping
    public String submitFeedback(@PathVariable String reference,
                                 @Valid @ModelAttribute("feedbackForm") FeedbackForm form,
                                 BindingResult br,
                                 Model model,
                                 RedirectAttributes ra) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());

        if (br.hasErrors()) {
            model.addAttribute("booking", booking);
            return "passenger/feedback-form";
        }

        try {
            feedbackService.submitFeedback(reference, form.rating(), form.comment(), passenger.getId());
            ra.addFlashAttribute("successMessage", "Thank you! Your feedback has been submitted successfully.");
            return "redirect:/passenger/bookings";
        } catch (Exception ex) {
            model.addAttribute("booking", booking);
            model.addAttribute("errorMessage", ex.getMessage());
            return "passenger/feedback-form";
        }
    }
}
