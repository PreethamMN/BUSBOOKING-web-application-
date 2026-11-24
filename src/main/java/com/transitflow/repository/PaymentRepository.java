package com.transitflow.repository;

import com.transitflow.domain.enums.PaymentStatus;
import com.transitflow.domain.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByBookingId(Long bookingId);

    List<Payment> findByCreatedAtBetween(java.time.LocalDateTime start, java.time.LocalDateTime end);

    List<Payment> findByStatusAndPaidAtBetween(PaymentStatus status, java.time.LocalDateTime start, java.time.LocalDateTime end);

    Optional<Payment> findFirstByBookingIdAndStatus(Long bookingId, PaymentStatus status);

    Optional<Payment> findByIdempotencyKeyAndStatus(String idempotencyKey, PaymentStatus status);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'SUCCESS' AND p.paidAt >= :since")
    java.math.BigDecimal sumSuccessfulPaymentsSince(@org.springframework.data.repository.query.Param("since") java.time.LocalDateTime since);
}
