package com.transitflow.service.feedback;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.*;
import com.transitflow.dto.FeedbackSummary;
import com.transitflow.dto.RouteRatingDto;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.FeedbackRepository;
import com.transitflow.service.report.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FeedbackEligibilityTest {

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private AuditService auditService;

    private DefaultFeedbackService feedbackService;
    private Passenger passenger;
    private Route route;
    private Bus bus;
    private Trip trip;
    private Booking booking;

    @BeforeEach
    void setUp() {
        feedbackService = new DefaultFeedbackService(feedbackRepository, bookingRepository, auditService);

        passenger = new Passenger("Alice Traveler", "alice@test.com", "pass", "PSG-101", "+919876543210");
        ReflectionTestUtils.setField(passenger, "id", 101L);

        route = new Route("BLR-MYS", "Bangalore", "Mysore", new BigDecimal("145.00"), 180);
        ReflectionTestUtils.setField(route, "id", 1L);

        bus = new Bus("KA-01-F-1111", BusCategory.AC, 40, 4, "WiFi");
        ReflectionTestUtils.setField(bus, "id", 2L);

        Driver driver = new Driver("Bob Driver", "bob@test.com", "pass", "+919876543211", "DL-111", LocalDate.now().plusYears(1));
        LocalDateTime dep = LocalDateTime.of(2026, 12, 1, 8, 0);
        trip = new Trip(null, route, bus, driver, dep.toLocalDate(), dep, dep.plusMinutes(180));
        ReflectionTestUtils.setField(trip, "id", 3L);

        booking = new Booking("TF-FDBK1", passenger, trip, new BigDecimal("350.00"), null);
        booking.confirm();
        ReflectionTestUtils.setField(booking, "id", 55L);
    }

    @Test
    @DisplayName("Rule 18: Feedback rejected if trip is not COMPLETED")
    void testTripNotCompletedRejected() {
        // trip is SCHEDULED
        when(bookingRepository.findByReference("TF-FDBK1")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> feedbackService.submitFeedback("TF-FDBK1", 5, "Great ride", 101L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("completed journeys");
    }

    @Test
    @DisplayName("Rule 18: Feedback rejected if booking is not CONFIRMED")
    void testBookingNotConfirmedRejected() {
        trip.changeStatus(TripStatus.BOARDING);
        trip.changeStatus(TripStatus.DEPARTED);
        trip.changeStatus(TripStatus.COMPLETED);

        Booking pendingBooking = new Booking("TF-PENDING", passenger, trip, new BigDecimal("350.00"), null);
        when(bookingRepository.findByReference("TF-PENDING")).thenReturn(Optional.of(pendingBooking));

        assertThatThrownBy(() -> feedbackService.submitFeedback("TF-PENDING", 4, "Good", 101L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("confirmed bookings");
    }

    @Test
    @DisplayName("Security: Feedback rejected if caller does not own the booking")
    void testNonOwnerRejected() {
        trip.changeStatus(TripStatus.BOARDING);
        trip.changeStatus(TripStatus.DEPARTED);
        trip.changeStatus(TripStatus.COMPLETED);

        when(bookingRepository.findByReference("TF-FDBK1")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> feedbackService.submitFeedback("TF-FDBK1", 5, "Awesome", 999L))
                .isInstanceOf(AccessDeniedToResourceException.class);
    }

    @Test
    @DisplayName("Rule 18: Duplicate feedback on same booking is rejected (once per booking)")
    void testDuplicateFeedbackRejected() {
        trip.changeStatus(TripStatus.BOARDING);
        trip.changeStatus(TripStatus.DEPARTED);
        trip.changeStatus(TripStatus.COMPLETED);

        when(bookingRepository.findByReference("TF-FDBK1")).thenReturn(Optional.of(booking));
        when(feedbackRepository.existsByBookingId(55L)).thenReturn(true);

        assertThatThrownBy(() -> feedbackService.submitFeedback("TF-FDBK1", 5, "Second review", 101L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already been submitted");
    }

    @Test
    @DisplayName("Rule 18: Rating must be within 1 to 5 stars")
    void testRatingRangeValidation() {
        trip.changeStatus(TripStatus.BOARDING);
        trip.changeStatus(TripStatus.DEPARTED);
        trip.changeStatus(TripStatus.COMPLETED);

        when(bookingRepository.findByReference("TF-FDBK1")).thenReturn(Optional.of(booking));
        when(feedbackRepository.existsByBookingId(55L)).thenReturn(false);

        assertThatThrownBy(() -> feedbackService.submitFeedback("TF-FDBK1", 6, "Exceeded rating", 101L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Rating must be between 1 and 5");

        assertThatThrownBy(() -> feedbackService.submitFeedback("TF-FDBK1", 0, "Zero stars", 101L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Rating must be between 1 and 5");
    }

    @Test
    @DisplayName("Rule 18: Successful feedback submission persists rating and audits action")
    void testSuccessfulFeedbackSubmission() {
        trip.changeStatus(TripStatus.BOARDING);
        trip.changeStatus(TripStatus.DEPARTED);
        trip.changeStatus(TripStatus.COMPLETED);

        when(bookingRepository.findByReference("TF-FDBK1")).thenReturn(Optional.of(booking));
        when(feedbackRepository.existsByBookingId(55L)).thenReturn(false);
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(i -> {
            Feedback f = i.getArgument(0);
            ReflectionTestUtils.setField(f, "id", 777L);
            return f;
        });

        Feedback saved = feedbackService.submitFeedback("TF-FDBK1", 5, "Very clean and punctual!", 101L);

        assertThat(saved).isNotNull();
        assertThat(saved.getRating()).isEqualTo(5);
        assertThat(saved.getComment()).isEqualTo("Very clean and punctual!");
        verify(feedbackRepository, times(1)).save(any(Feedback.class));
        verify(auditService, times(1)).record(eq(101L), eq("SUBMIT_FEEDBACK"), eq("Feedback"), eq(777L), anyString());
    }

    @Test
    @DisplayName("FeedbackSummary: computes route ratings via SQL AVG and bus ratings via Streams groupingBy")
    void testSummaryAggregations() {
        when(feedbackRepository.findAverageRatingPerRoute()).thenReturn(List.of(
                new RouteRatingDto(1L, "BLR-MYS", 4.5, 2L)
        ));

        Feedback f1 = new Feedback(booking, 5, "Excellent");
        Feedback f2 = new Feedback(booking, 4, "Good");
        when(feedbackRepository.findAll()).thenReturn(List.of(f1, f2));

        FeedbackSummary summary = feedbackService.getSummary();

        assertThat(summary.routeRatings()).hasSize(1);
        assertThat(summary.routeRatings().get(0).averageRating()).isEqualTo(4.5);

        assertThat(summary.busRatings()).hasSize(1);
        assertThat(summary.busRatings().get(0).registrationNumber()).isEqualTo("KA-01-F-1111");
        assertThat(summary.busRatings().get(0).averageRating()).isEqualTo(4.5);
        assertThat(summary.busRatings().get(0).reviewCount()).isEqualTo(2L);
    }
}
