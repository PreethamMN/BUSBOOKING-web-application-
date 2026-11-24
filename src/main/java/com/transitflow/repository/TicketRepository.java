package com.transitflow.repository;

import com.transitflow.domain.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByBookingId(Long bookingId);

    Optional<Ticket> findByTicketNumber(String ticketNumber);

    @Query("SELECT t FROM Ticket t JOIN FETCH t.booking b JOIN FETCH b.trip tr JOIN FETCH tr.route r WHERE b.reference = :reference")
    Optional<Ticket> findByBookingReference(@Param("reference") String reference);
}
