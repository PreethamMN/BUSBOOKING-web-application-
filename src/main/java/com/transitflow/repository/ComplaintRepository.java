package com.transitflow.repository;

import com.transitflow.domain.enums.ComplaintCategory;
import com.transitflow.domain.enums.ComplaintStatus;
import com.transitflow.domain.model.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    List<Complaint> findByPassengerIdOrderByCreatedAtDesc(Long passengerId);

    @Query("SELECT c FROM Complaint c " +
           "JOIN FETCH c.passenger p " +
           "LEFT JOIN FETCH c.booking b " +
           "WHERE (:status IS NULL OR c.status = :status) " +
           "AND (:category IS NULL OR c.category = :category) " +
           "ORDER BY c.createdAt DESC")
    List<Complaint> findWithFilters(@Param("status") ComplaintStatus status,
                                    @Param("category") ComplaintCategory category);

    @Query("SELECT DISTINCT c FROM Complaint c " +
           "JOIN FETCH c.passenger p " +
           "LEFT JOIN FETCH c.booking b " +
           "LEFT JOIN FETCH c.responses r " +
           "WHERE c.id = :id")
    Optional<Complaint> findByIdWithDetails(@Param("id") Long id);
}
