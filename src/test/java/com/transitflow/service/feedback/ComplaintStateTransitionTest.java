package com.transitflow.service.feedback;

import com.transitflow.domain.enums.ComplaintCategory;
import com.transitflow.domain.enums.ComplaintStatus;
import com.transitflow.domain.model.Complaint;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.User;
import com.transitflow.exception.InvalidComplaintStatusTransitionException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.ComplaintRepository;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.repository.UserRepository;
import com.transitflow.service.notification.NotificationService;
import com.transitflow.service.report.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ComplaintStateTransitionTest {

    @Mock
    private ComplaintRepository complaintRepository;
    @Mock
    private PassengerRepository passengerRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditService auditService;

    private DefaultComplaintService complaintService;
    private Passenger passenger;
    private Complaint complaint;

    @BeforeEach
    void setUp() {
        complaintService = new DefaultComplaintService(
                complaintRepository,
                passengerRepository,
                bookingRepository,
                userRepository,
                notificationService,
                auditService
        );

        passenger = new Passenger("Charlie", "charlie@test.com", "pass", "PSG-303", "+919800000303");
        ReflectionTestUtils.setField(passenger, "id", 303L);

        complaint = new Complaint(passenger, null, ComplaintCategory.DELAY, "Bus delayed by 2 hours", "Delay explanation");
        ReflectionTestUtils.setField(complaint, "id", 1L);
    }

    @ParameterizedTest(name = "{0} -> {1} allowed={2}")
    @CsvSource({
            "OPEN, OPEN, true",
            "OPEN, IN_PROGRESS, true",
            "OPEN, RESOLVED, true",
            "OPEN, CLOSED, true",
            "IN_PROGRESS, IN_PROGRESS, true",
            "IN_PROGRESS, RESOLVED, true",
            "IN_PROGRESS, CLOSED, true",
            "IN_PROGRESS, OPEN, false",
            "RESOLVED, RESOLVED, true",
            "RESOLVED, CLOSED, true",
            "RESOLVED, OPEN, true",
            "RESOLVED, IN_PROGRESS, false",
            "CLOSED, CLOSED, true",
            "CLOSED, OPEN, true",
            "CLOSED, IN_PROGRESS, false",
            "CLOSED, RESOLVED, false"
    })
    @DisplayName("State Transition Table: validates all permitted and prohibited ComplaintStatus transitions")
    void testComplaintStatusTransitions(ComplaintStatus from, ComplaintStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    @DisplayName("Complaint: throws InvalidComplaintStatusTransitionException on illegal status change")
    void testInvalidStatusTransitionThrowsException() {
        complaint.changeStatus(ComplaintStatus.IN_PROGRESS);

        // Attempting to transition from IN_PROGRESS back to OPEN is illegal
        assertThatThrownBy(() -> complaint.changeStatus(ComplaintStatus.OPEN))
                .isInstanceOf(InvalidComplaintStatusTransitionException.class)
                .hasMessageContaining("Cannot transition complaint status from IN_PROGRESS to OPEN");
    }

    @Test
    @DisplayName("ComplaintService: responding to complaint records response, changes status, and notifies passenger")
    void testRespondToComplaint() {
        User adminUser = new Passenger("Admin Staff", "admin@test.com", "pass", "ADM-1", "+919999999990");
        ReflectionTestUtils.setField(adminUser, "id", 50L);

        when(complaintRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(complaint));
        when(userRepository.findById(50L)).thenReturn(Optional.of(adminUser));
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(i -> i.getArgument(0));

        Complaint updated = complaintService.respondToComplaint(
                1L, 50L, "We have investigated and compensated your fare.", ComplaintStatus.RESOLVED
        );

        assertThat(updated.getStatus()).isEqualTo(ComplaintStatus.RESOLVED);
        assertThat(updated.getResponses()).hasSize(1);
        assertThat(updated.getResponses().get(0).getMessage()).contains("investigated");

        verify(notificationService, times(1)).sendNotification(
                eq(303L), anyString(), anyString(), any()
        );
        verify(auditService, times(1)).record(eq(50L), eq("RESPOND_COMPLAINT"), eq("Complaint"), eq(1L), anyString());
    }
}
