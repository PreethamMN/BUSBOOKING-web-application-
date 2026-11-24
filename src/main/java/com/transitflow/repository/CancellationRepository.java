package com.transitflow.repository;

import com.transitflow.domain.model.Cancellation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CancellationRepository extends JpaRepository<Cancellation, Long> {

    Optional<Cancellation> findByBookingId(Long bookingId);

    @Query("SELECT c FROM Cancellation c WHERE c.booking.reference = :reference")
    Optional<Cancellation> findByBookingReference(@Param("reference") String reference);

    boolean existsByBookingId(Long bookingId);

    List<Cancellation> findByCancelledAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT COUNT(c) FROM Cancellation c WHERE c.cancelledAt >= :since")
    long countCancellationsSince(@Param("since") LocalDateTime since);
}
