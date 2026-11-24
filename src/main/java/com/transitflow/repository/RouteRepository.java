package com.transitflow.repository;

import com.transitflow.domain.model.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {
    Optional<Route> findByCode(String code);
    boolean existsByCode(String code);
    List<Route> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);
    List<Route> findByActiveTrue();
}
