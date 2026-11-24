package com.transitflow.repository;

import com.transitflow.domain.model.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findByActiveTrue();

    List<Schedule> findByRouteId(Long routeId);

    List<Schedule> findByDefaultBusId(Long busId);

    List<Schedule> findByDefaultDriverId(Long driverId);

    @Query("SELECT s FROM Schedule s JOIN FETCH s.route r JOIN FETCH s.defaultBus b JOIN FETCH s.defaultDriver d WHERE s.active = true")
    List<Schedule> findAllActiveWithDetails();

    @Query("SELECT s FROM Schedule s JOIN FETCH s.route r JOIN FETCH s.defaultBus b JOIN FETCH s.defaultDriver d ORDER BY s.id DESC")
    List<Schedule> findAllWithDetails();
}
