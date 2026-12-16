package com.transitflow.service.report;

import com.transitflow.domain.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service contract capturing administrative audit logs across master operations.
 */
public interface AuditService {

    AuditLog record(Long actorUserId, String action, String entityType, Long entityId, String details);

    List<AuditLog> listAll();

    List<AuditLog> listFiltered(Long actorUserId, String entityType, java.time.LocalDate startDate, java.time.LocalDate endDate);

    Page<AuditLog> listFilteredPaged(Long actorUserId, String entityType, java.time.LocalDate startDate, java.time.LocalDate endDate, Pageable pageable);

    List<AuditLog> findByEntity(String entityType, Long entityId);
}
