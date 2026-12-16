package com.transitflow.service.report;

import com.transitflow.domain.model.AuditLog;
import com.transitflow.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Default implementation of AuditService capturing administrative audit logs across master operations.
 */
@Service
@Transactional
public class DefaultAuditService implements AuditService {

    private static final Logger log = LoggerFactory.getLogger(DefaultAuditService.class);

    private final AuditLogRepository auditLogRepository;

    public DefaultAuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog record(Long actorUserId, String action, String entityType, Long entityId, String details) {
        AuditLog auditLog = new AuditLog(actorUserId, action, entityType, entityId, details);
        AuditLog saved = auditLogRepository.save(auditLog);
        log.info("AUDIT: Actor {} performed {} on {} ID {}: {}", actorUserId, action, entityType, entityId, details);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> listAll() {
        return auditLogRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> listFiltered(Long actorUserId, String entityType, java.time.LocalDate startDate, java.time.LocalDate endDate) {
        java.time.LocalDateTime start = startDate != null ? startDate.atStartOfDay() : null;
        java.time.LocalDateTime end = endDate != null ? endDate.atTime(23, 59, 59) : null;
        String normalizedEntity = entityType != null && !entityType.isBlank() ? entityType.trim() : null;
        return auditLogRepository.findWithFilters(actorUserId, normalizedEntity, start, end);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> listFilteredPaged(Long actorUserId, String entityType, java.time.LocalDate startDate, java.time.LocalDate endDate, Pageable pageable) {
        java.time.LocalDateTime start = startDate != null ? startDate.atStartOfDay() : null;
        java.time.LocalDateTime end = endDate != null ? endDate.atTime(23, 59, 59) : null;
        String normalizedEntity = entityType != null && !entityType.isBlank() ? entityType.trim() : null;
        return auditLogRepository.findWithFiltersPaged(actorUserId, normalizedEntity, start, end, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByEntity(String entityType, Long entityId) {
        return auditLogRepository.findByEntityTypeAndEntityId(entityType, entityId);
    }
}
