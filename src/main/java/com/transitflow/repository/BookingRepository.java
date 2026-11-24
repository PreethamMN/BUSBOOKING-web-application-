package com.transitflow.repository;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByReference(String reference);

    boolean existsByReference(String reference);

    List<Booking> findByPassengerIdOrderByCreatedAtDesc(Long passengerId);

    List<Booking> findByStatusAndHoldExpiresAtBefore(BookingStatus status, LocalDateTime now);

    @Query("SELECT DISTINCT b FROM Booking b " +
           "LEFT JOIN FETCH b.bookingSeats bs " +
           "LEFT JOIN FETCH bs.tripSeat ts " +
           "WHERE b.status = :status AND b.holdExpiresAt < :now")
    List<Booking> findExpiredPendingBookings(@Param("status") BookingStatus status, @Param("now") LocalDateTime now);

    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.passenger p " +
           "JOIN FETCH b.trip t " +
           "JOIN FETCH t.route r " +
           "JOIN FETCH t.bus bus " +
           "LEFT JOIN FETCH b.bookingSeats bs " +
           "WHERE b.reference = :reference")
    Optional<Booking> findByReferenceWithDetails(@Param("reference") String reference);

    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.passenger p " +
           "JOIN FETCH b.trip t " +
           "JOIN FETCH t.route r " +
           "JOIN FETCH t.bus bus " +
           "LEFT JOIN FETCH b.bookingSeats bs " +
           "WHERE b.passenger.id = :passengerId " +
           "ORDER BY b.createdAt DESC")
    List<Booking> findByPassengerIdWithDetails(@Param("passengerId") Long passengerId);
}
