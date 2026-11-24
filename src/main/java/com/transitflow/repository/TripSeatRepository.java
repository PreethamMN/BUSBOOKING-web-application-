package com.transitflow.repository;

import com.transitflow.domain.enums.SeatStatus;
import com.transitflow.domain.model.TripSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TripSeatRepository extends JpaRepository<TripSeat, Long> {

    List<TripSeat> findByTripIdOrderBySeatNumberAsc(Long tripId);

    Optional<TripSeat> findByTripIdAndSeatNumber(Long tripId, String seatNumber);

    List<TripSeat> findByTripIdAndSeatNumberIn(Long tripId, Collection<String> seatNumbers);

    long countByTripIdAndStatus(Long tripId, SeatStatus status);

    long countByTripId(Long tripId);

    @Query("SELECT COUNT(s) FROM TripSeat s WHERE s.trip.id = :tripId AND (s.status = 'AVAILABLE' OR (s.status = 'HELD' AND s.heldUntil < CURRENT_TIMESTAMP))")
    long countAvailableSeats(@Param("tripId") Long tripId);

    @Query("SELECT s.trip.id, COUNT(s) FROM TripSeat s WHERE s.trip.id IN :tripIds AND (s.status = 'AVAILABLE' OR (s.status = 'HELD' AND s.heldUntil < :now)) GROUP BY s.trip.id")
    List<Object[]> countAvailableSeatsForTrips(@Param("tripIds") Collection<Long> tripIds, @Param("now") java.time.LocalDateTime now);

    @Query("SELECT COUNT(s) FROM TripSeat s WHERE s.trip.status IN ('DEPARTED', 'COMPLETED')")
    long countSeatsOnCompletedAndDepartedTrips();

    @Query("SELECT COUNT(s) FROM TripSeat s WHERE s.trip.status IN ('DEPARTED', 'COMPLETED') AND s.status = 'BOOKED'")
    long countBookedSeatsOnCompletedAndDepartedTrips();
}
