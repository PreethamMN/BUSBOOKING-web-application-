package com.transitflow.repository;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.BusStatus;
import com.transitflow.domain.model.Bus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BusRepository extends JpaRepository<Bus, Long> {
    Optional<Bus> findByRegistrationNumber(String registrationNumber);
    boolean existsByRegistrationNumber(String registrationNumber);
    List<Bus> findByStatus(BusStatus status);
    long countByStatus(BusStatus status);
    List<Bus> findByCategory(BusCategory category);

    @Query("SELECT b FROM Bus b LEFT JOIN FETCH b.maintenanceHistory WHERE b.id = :id")
    Optional<Bus> findByIdWithMaintenance(@Param("id") Long id);
}
