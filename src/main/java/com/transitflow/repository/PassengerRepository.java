package com.transitflow.repository;

import com.transitflow.domain.model.Passenger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PassengerRepository extends JpaRepository<Passenger, Long> {
    Optional<Passenger> findByPassengerCode(String passengerCode);

    Optional<Passenger> findByEmail(String email);
}
