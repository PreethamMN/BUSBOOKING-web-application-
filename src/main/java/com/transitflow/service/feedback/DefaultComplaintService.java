package com.transitflow.service.feedback;

import com.transitflow.domain.enums.ComplaintCategory;
import com.transitflow.domain.enums.ComplaintStatus;
import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Complaint;
import com.transitflow.domain.model.ComplaintResponse;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.User;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.BookingRepository;
import com.transitflow.repository.ComplaintRepository;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.repository.UserRepository;
import com.transitflow.service.notification.NotificationService;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Default implementation of ComplaintService handling complaints and administrative resolution threads.
 */
@Service
@Transactional
public class DefaultComplaintService implements ComplaintService {

    private static final Logger log = LoggerFactory.getLogger(DefaultComplaintService.class);

    private final ComplaintRepository complaintRepository;
    private final PassengerRepository passengerRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public DefaultComplaintService(ComplaintRepository complaintRepository,
                                  PassengerRepository passengerRepository,
                                  BookingRepository bookingRepository,
                                  UserRepository userRepository,
                                  NotificationService notificationService,
                                  AuditService auditService) {
        this.complaintRepository = complaintRepository;
        this.passengerRepository = passengerRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Override
    public Complaint submitComplaint(Long passengerUserId, String bookingReference,
                                     ComplaintCategory category, String title, String description) {
        Passenger passenger = passengerRepository.findById(passengerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found with ID: " + passengerUserId));

        Booking booking = null;
        if (bookingReference != null && !bookingReference.trim().isEmpty()) {
            booking = bookingRepository.findByReference(bookingReference.trim()).orElse(null);
            if (booking != null && !booking.getPassenger().getId().equals(passengerUserId)) {
                throw new AccessDeniedToResourceException("Access denied: You do not own booking reference " + bookingReference);
            }
        }

        Complaint complaint = new Complaint(passenger, booking, category, title, description);
        Complaint saved = complaintRepository.save(complaint);

        auditService.record(passengerUserId, "SUBMIT_COMPLAINT", "Complaint", saved.getId(),
                "Submitted complaint [" + category + "]: " + title);
        log.info("Passenger {} submitted complaint ID {} (Category: {})", passengerUserId, saved.getId(), category);

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Complaint getRequiredComplaint(Long id) {
        return complaintRepository.findByIdWithDetails(id)
                .or(() -> complaintRepository.findById(id))
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Complaint getRequiredComplaintForPassenger(Long id, Long passengerUserId) {
        Complaint complaint = getRequiredComplaint(id);
        if (!complaint.getPassenger().getId().equals(passengerUserId)) {
            throw new AccessDeniedToResourceException("Access denied: You do not own complaint ID " + id);
        }
        return complaint;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Complaint> getComplaintsForPassenger(Long passengerUserId) {
        return complaintRepository.findByPassengerIdOrderByCreatedAtDesc(passengerUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Complaint> listComplaints(ComplaintStatus status, ComplaintCategory category) {
        return complaintRepository.findWithFilters(status, category);
    }

    @Override
    public Complaint respondToComplaint(Long complaintId, Long responderUserId, String message, ComplaintStatus newStatus) {
        Complaint complaint = getRequiredComplaint(complaintId);
        User responder = userRepository.findById(responderUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Responder user not found with ID: " + responderUserId));

        ComplaintResponse response = new ComplaintResponse(complaint, responder, responder.getRole().name(), message);
        complaint.addResponse(response);

        if (newStatus != null && newStatus != complaint.getStatus()) {
            ComplaintStatus prev = complaint.getStatus();
            complaint.changeStatus(newStatus);
            log.info("Complaint {} status moved from {} to {} upon response", complaintId, prev, newStatus);
        }

        Complaint saved = complaintRepository.save(complaint);

        // Notify passenger of admin response
        try {
            notificationService.sendNotification(
                    complaint.getPassenger().getId(),
                    "Response to Complaint: " + complaint.getTitle(),
                    "An official response has been posted to your complaint: \"" + message + "\"",
                    NotificationType.SYSTEM
            );
        } catch (Exception ex) {
            log.warn("Failed to notify passenger of complaint response: {}", ex.getMessage());
        }

        auditService.record(responderUserId, "RESPOND_COMPLAINT", "Complaint", saved.getId(),
                "Posted response to complaint ID " + saved.getId() + " (Status: " + saved.getStatus() + ")");

        return saved;
    }

    @Override
    public Complaint updateStatus(Long complaintId, ComplaintStatus newStatus, Long actorUserId) {
        Complaint complaint = getRequiredComplaint(complaintId);
        ComplaintStatus previous = complaint.getStatus();
        complaint.changeStatus(newStatus);
        Complaint saved = complaintRepository.save(complaint);

        // Notify passenger of status change
        try {
            notificationService.sendNotification(
                    complaint.getPassenger().getId(),
                    "Complaint Status Updated: " + complaint.getTitle(),
                    "Your complaint status has been updated from " + previous + " to " + newStatus + ".",
                    NotificationType.SYSTEM
            );
        } catch (Exception ex) {
            log.warn("Failed to notify passenger of complaint status change: {}", ex.getMessage());
        }

        auditService.record(actorUserId, "UPDATE_COMPLAINT_STATUS", "Complaint", saved.getId(),
                "Changed complaint status from " + previous + " to " + newStatus);
        log.info("Complaint {} status changed from {} to {} by user {}", complaintId, previous, newStatus, actorUserId);

        return saved;
    }
}
