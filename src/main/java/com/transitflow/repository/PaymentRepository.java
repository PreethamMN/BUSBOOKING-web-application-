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

    Optional<Payment> findByIdempotencyKeyAndStatus(String idempotencyKey, PaymentStatus status);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
}
