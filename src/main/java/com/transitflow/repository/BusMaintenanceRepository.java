package com.transitflow.repository;

import com.transitflow.domain.model.BusMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BusMaintenanceRepository extends JpaRepository<BusMaintenance, Long> {
    List<BusMaintenance> findByBusId(Long busId);
}
