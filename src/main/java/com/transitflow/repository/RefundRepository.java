package com.transitflow.repository;

import com.transitflow.domain.enums.RefundStatus;
import com.transitflow.domain.model.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByStatus(RefundStatus status);

    List<Refund> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<Refund> findByStatusAndProcessedAtBetween(RefundStatus status, LocalDateTime start, LocalDateTime end);

    List<Refund> findByBookingId(Long bookingId);

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM Refund r WHERE r.status = :status AND r.processedAt >= :since")
    BigDecimal sumProcessedRefundsSince(@Param("status") RefundStatus status, @Param("since") LocalDateTime since);
}
