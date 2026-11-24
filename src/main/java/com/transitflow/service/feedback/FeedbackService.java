package com.transitflow.service.feedback;

import com.transitflow.domain.model.Feedback;
import com.transitflow.dto.FeedbackSummary;

import java.util.List;
import java.util.Optional;

/**
 * Service managing journey reviews, ratings, and feedback summaries per PRD §6.14 and Rule 18.
 */
public interface FeedbackService {

    Feedback submitFeedback(String bookingReference, int rating, String comment, Long passengerUserId);

    Optional<Feedback> getFeedbackForBooking(String bookingReference);

    List<Feedback> getFeedbackForRoute(Long routeId);

    List<Feedback> getFeedbackForBus(Long busId);

    List<Feedback> listRecentFeedback();

    FeedbackSummary getSummary();
}
