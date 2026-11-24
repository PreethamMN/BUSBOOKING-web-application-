package com.transitflow.repository;

import com.transitflow.domain.model.Feedback;
import com.transitflow.dto.RouteRatingDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByBookingId(Long bookingId);

    @Query("SELECT f FROM Feedback f WHERE f.booking.reference = :reference")
    Optional<Feedback> findByBookingReference(@Param("reference") String reference);

    boolean existsByBookingId(Long bookingId);

    List<Feedback> findByRouteId(Long routeId);

    List<Feedback> findByBusId(Long busId);

    List<Feedback> findByPassengerId(Long passengerId);

    @Query("SELECT new com.transitflow.dto.RouteRatingDto(r.id, r.code, AVG(f.rating), COUNT(f)) " +
           "FROM Feedback f JOIN f.route r " +
           "GROUP BY r.id, r.code")
    List<RouteRatingDto> findAverageRatingPerRoute();
}
