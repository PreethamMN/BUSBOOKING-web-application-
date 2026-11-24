package com.transitflow.service.report;

import com.transitflow.domain.model.AuditLog;

import java.util.List;

/**
 * Service contract capturing administrative audit logs across master operations.
 */
public interface AuditService {

    AuditLog record(Long actorUserId, String action, String entityType, Long entityId, String details);

    List<AuditLog> listAll();

    List<AuditLog> listFiltered(Long actorUserId, String entityType, java.time.LocalDate startDate, java.time.LocalDate endDate);

    List<AuditLog> findByEntity(String entityType, Long entityId);
}
