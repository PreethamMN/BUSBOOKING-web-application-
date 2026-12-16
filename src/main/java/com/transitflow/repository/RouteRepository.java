package com.transitflow.repository;

import com.transitflow.domain.model.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {
    Optional<Route> findByCode(String code);
    boolean existsByCode(String code);
    List<Route> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);
    List<Route> findByActiveTrue();

    @Query("SELECT r FROM Route r LEFT JOIN FETCH r.stops WHERE r.id = :id")
    Optional<Route> findByIdWithStops(@Param("id") Long id);

    @Query("SELECT DISTINCT r FROM Route r LEFT JOIN FETCH r.stops WHERE r.active = true")
    List<Route> findByActiveTrueWithStops();

    @Query("SELECT DISTINCT r FROM Route r LEFT JOIN FETCH r.stops WHERE UPPER(r.source) = UPPER(:source) AND UPPER(r.destination) = UPPER(:destination)")
    List<Route> findBySourceAndDestinationWithStops(@Param("source") String source, @Param("destination") String destination);
}
