package com.transitflow.repository;

import com.transitflow.domain.model.BusLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BusLocationRepository extends JpaRepository<BusLocation, Long> {

    Optional<BusLocation> findFirstByTripIdOrderByRecordedAtDesc(Long tripId);

    List<BusLocation> findByTripIdOrderByRecordedAtAsc(Long tripId);

    List<BusLocation> findByTripIdOrderByRecordedAtDesc(Long tripId);

    void deleteByTripId(Long tripId);
}
