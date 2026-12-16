package com.transitflow.repository;

import com.transitflow.domain.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByEntityTypeAndEntityId(String entityType, Long entityId);

    @Query("SELECT a FROM AuditLog a " +
           "WHERE (:actorUserId IS NULL OR a.actorUserId = :actorUserId) " +
           "AND (:entityType IS NULL OR LOWER(a.entityType) = LOWER(:entityType)) " +
           "AND (:start IS NULL OR a.createdAt >= :start) " +
           "AND (:end IS NULL OR a.createdAt <= :end) " +
           "ORDER BY a.createdAt DESC")
    List<AuditLog> findWithFilters(@Param("actorUserId") Long actorUserId,
                                   @Param("entityType") String entityType,
                                   @Param("start") LocalDateTime start,
                                   @Param("end") LocalDateTime end);

    @Query("SELECT a FROM AuditLog a " +
           "WHERE (:actorUserId IS NULL OR a.actorUserId = :actorUserId) " +
           "AND (:entityType IS NULL OR LOWER(a.entityType) = LOWER(:entityType)) " +
           "AND (:start IS NULL OR a.createdAt >= :start) " +
           "AND (:end IS NULL OR a.createdAt <= :end) " +
           "ORDER BY a.createdAt DESC")
    Page<AuditLog> findWithFiltersPaged(@Param("actorUserId") Long actorUserId,
                                        @Param("entityType") String entityType,
                                        @Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end,
                                        Pageable pageable);
}

