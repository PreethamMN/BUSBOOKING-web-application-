package com.transitflow.service.feedback;

import com.transitflow.domain.enums.ComplaintCategory;
import com.transitflow.domain.enums.ComplaintStatus;
import com.transitflow.domain.model.Complaint;

import java.util.List;

/**
 * Service managing customer grievance tracking, responses, and lifecycle state changes per PRD §6.14.
 */
public interface ComplaintService {

    Complaint submitComplaint(Long passengerUserId, String bookingReference, ComplaintCategory category, String title, String description);

    Complaint getRequiredComplaint(Long id);

    Complaint getRequiredComplaintForPassenger(Long id, Long passengerUserId);

    List<Complaint> getComplaintsForPassenger(Long passengerUserId);

    List<Complaint> listComplaints(ComplaintStatus status, ComplaintCategory category);

    Complaint respondToComplaint(Long complaintId, Long responderUserId, String message, ComplaintStatus newStatus);

    Complaint updateStatus(Long complaintId, ComplaintStatus newStatus, Long actorUserId);
}
