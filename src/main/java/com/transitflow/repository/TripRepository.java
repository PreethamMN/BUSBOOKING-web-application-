package com.transitflow.repository;

import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TripRepository extends JpaRepository<Trip, Long> {

    boolean existsByScheduleIdAndTripDate(Long scheduleId, LocalDate tripDate);

    Optional<Trip> findByScheduleIdAndTripDate(Long scheduleId, LocalDate tripDate);

    @Query("SELECT t FROM Trip t JOIN FETCH t.route r LEFT JOIN FETCH r.stops JOIN FETCH t.bus b JOIN FETCH t.driver d WHERE t.id = :id")
    Optional<Trip> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT DISTINCT t FROM Trip t JOIN FETCH t.route r LEFT JOIN FETCH r.stops JOIN FETCH t.bus b JOIN FETCH t.driver d WHERE t.status IN :statuses")
    List<Trip> findByStatusInWithDetails(@Param("statuses") List<TripStatus> statuses);

    @Query("SELECT t FROM Trip t " +
           "JOIN FETCH t.route r " +
           "JOIN FETCH t.bus b " +
           "JOIN FETCH t.driver d " +
           "WHERE t.tripDate = :date " +
           "AND UPPER(r.source) = UPPER(:source) " +
           "AND UPPER(r.destination) = UPPER(:destination) " +
           "AND t.status IN ('SCHEDULED', 'DELAYED') " +
           "AND t.departureAt > :now " +
           "ORDER BY t.departureAt ASC")
    List<Trip> findSearchCandidateTrips(@Param("source") String source,
                                        @Param("destination") String destination,
                                        @Param("date") LocalDate date,
                                        @Param("now") LocalDateTime now);

    @Query("SELECT DISTINCT t FROM Trip t " +
           "JOIN FETCH t.route r " +
           "LEFT JOIN FETCH r.stops " +
           "JOIN FETCH t.bus b " +
           "JOIN FETCH t.driver d " +
           "WHERE t.tripDate = :date " +
           "AND t.status IN ('SCHEDULED', 'DELAYED') " +
           "AND t.departureAt > :now " +
           "AND r.active = true " +
           "ORDER BY t.departureAt ASC")
    List<Trip> findBookableTripsOnDateWithStops(@Param("date") LocalDate date,
                                                @Param("now") LocalDateTime now);

    @Query("SELECT DISTINCT t FROM Trip t " +
           "JOIN FETCH t.route r " +
           "LEFT JOIN FETCH r.stops " +
           "WHERE t.tripDate BETWEEN :startDate AND :endDate " +
           "AND t.status IN ('SCHEDULED', 'DELAYED') " +
           "AND t.departureAt > :now " +
           "AND r.active = true " +
           "ORDER BY t.tripDate ASC, t.departureAt ASC")
    List<Trip> findBookableTripsBetweenDatesWithStops(@Param("startDate") LocalDate startDate,
                                                      @Param("endDate") LocalDate endDate,
                                                      @Param("now") LocalDateTime now);

    List<Trip> findByTripDate(LocalDate tripDate);

    List<Trip> findByDepartureAtBetween(LocalDateTime start, LocalDateTime end);

    long countByTripDate(LocalDate tripDate);

    List<Trip> findByTripDateAndRouteId(LocalDate tripDate, Long routeId);

    List<Trip> findByDriverIdOrderByDepartureAtDesc(Long driverId);

    @Query("SELECT t FROM Trip t WHERE t.driver.id = :driverId AND t.departureAt >= :start ORDER BY t.departureAt ASC")
    List<Trip> findUpcomingByDriverId(@Param("driverId") Long driverId, @Param("start") LocalDateTime start);

    @Query("SELECT t FROM Trip t WHERE t.driver.id = :driverId AND t.tripDate = :today ORDER BY t.departureAt ASC")
    List<Trip> findTodayByDriverId(@Param("driverId") Long driverId, @Param("today") LocalDate today);

    List<Trip> findByBusIdAndStatusNot(Long busId, TripStatus status);

    List<Trip> findByDriverIdAndStatusNot(Long driverId, TripStatus status);

    @Query("SELECT t FROM Trip t WHERE t.bus.id = :busId AND t.status != :excludedStatus AND t.tripDate BETWEEN :startDate AND :endDate")
    List<Trip> findCandidateOverlapsForBus(@Param("busId") Long busId,
                                           @Param("startDate") LocalDate startDate,
                                           @Param("endDate") LocalDate endDate,
                                           @Param("excludedStatus") TripStatus excludedStatus);

    @Query("SELECT t FROM Trip t WHERE t.driver.id = :driverId AND t.status != :excludedStatus AND t.tripDate BETWEEN :startDate AND :endDate")
    List<Trip> findCandidateOverlapsForDriver(@Param("driverId") Long driverId,
                                              @Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate,
                                              @Param("excludedStatus") TripStatus excludedStatus);

    @Query("SELECT t FROM Trip t JOIN FETCH t.route r JOIN FETCH t.bus b JOIN FETCH t.driver d WHERE (:date IS NULL OR t.tripDate = :date) AND (:routeId IS NULL OR r.id = :routeId) AND (:status IS NULL OR t.status = :status) ORDER BY t.departureAt DESC")
    List<Trip> searchTrips(@Param("date") LocalDate date,
                           @Param("routeId") Long routeId,
                           @Param("status") TripStatus status);
}
