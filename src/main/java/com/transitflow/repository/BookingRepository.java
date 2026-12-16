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

    List<Booking> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<Booking> findByStatusAndCreatedAtBetween(BookingStatus status, LocalDateTime start, LocalDateTime end);

    List<Booking> findByTripId(Long tripId);

    List<Booking> findByTripIdAndStatus(Long tripId, BookingStatus status);

    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.passenger p " +
           "JOIN FETCH b.trip t " +
           "JOIN FETCH t.route r " +
           "WHERE b.status = :status AND b.reminderSent = false " +
           "AND t.departureAt BETWEEN :start AND :end")
    List<Booking> findBookingsNeedingReminder(@Param("status") BookingStatus status,
                                             @Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.createdAt >= :since")
    long countBookingsSince(@Param("since") LocalDateTime since);

    @Query("SELECT new com.transitflow.dto.RouteBookingCount(r.code, CONCAT(r.source, ' -> ', r.destination), COUNT(b)) " +
           "FROM Booking b JOIN b.trip t JOIN t.route r " +
           "GROUP BY r.code, r.source, r.destination " +
           "ORDER BY COUNT(b) DESC")
    List<com.transitflow.dto.RouteBookingCount> findTopRoutes(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.passenger p " +
           "JOIN FETCH b.trip t " +
           "JOIN FETCH t.route r " +
           "JOIN FETCH t.bus bus " +
           "WHERE (:status IS NULL OR b.status = :status) " +
           "AND (:routeId IS NULL OR r.id = :routeId) " +
           "AND (:tripDate IS NULL OR t.tripDate = :tripDate) " +
           "AND (:reference IS NULL OR LOWER(b.reference) LIKE LOWER(CONCAT('%', :reference, '%'))) " +
           "ORDER BY b.createdAt DESC")
    List<Booking> findAdminBookingsWithFilters(@Param("status") BookingStatus status,
                                              @Param("routeId") Long routeId,
                                              @Param("tripDate") java.time.LocalDate tripDate,
                                              @Param("reference") String reference);

    @Query("SELECT b.id FROM Booking b " +
           "JOIN b.trip t " +
           "JOIN t.route r " +
           "WHERE (:status IS NULL OR b.status = :status) " +
           "AND (:routeId IS NULL OR r.id = :routeId) " +
           "AND (:tripDate IS NULL OR t.tripDate = :tripDate) " +
           "AND (:reference IS NULL OR LOWER(b.reference) LIKE LOWER(CONCAT('%', :reference, '%'))) " +
           "ORDER BY b.createdAt DESC")
    org.springframework.data.domain.Page<Long> findAdminBookingIdsPaged(
            @Param("status") BookingStatus status,
            @Param("routeId") Long routeId,
            @Param("tripDate") java.time.LocalDate tripDate,
            @Param("reference") String reference,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT DISTINCT b FROM Booking b " +
           "JOIN FETCH b.passenger p " +
           "JOIN FETCH b.trip t " +
           "JOIN FETCH t.route r " +
           "JOIN FETCH t.bus bus " +
           "LEFT JOIN FETCH b.bookingSeats bs " +
           "WHERE b.id IN :ids " +
           "ORDER BY b.createdAt DESC")
    List<Booking> findAllByIdInWithDetails(@Param("ids") List<Long> ids);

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
