package com.transitflow.web;

import com.transitflow.domain.model.Feedback;
import com.transitflow.dto.FeedbackSummary;
import com.transitflow.service.feedback.FeedbackService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * Controller for administrators to monitor journey ratings and performance analytics per PRD §6.14.
 */
@Controller
@RequestMapping("/admin/feedback")
@PreAuthorize("hasAnyRole('TRANSPORT_ADMIN', 'SUPER_ADMIN')")
public class AdminFeedbackController {

    private final FeedbackService feedbackService;

    public AdminFeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping
    public String viewFeedbackDashboard(Model model) {
        FeedbackSummary summary = feedbackService.getSummary();
        List<Feedback> feedbacks = feedbackService.listRecentFeedback();

        model.addAttribute("summary", summary);
        model.addAttribute("feedbacks", feedbacks);
        return "admin/feedback";
    }
}
