package com.transitflow.repository;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.FareRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FareRuleRepository extends JpaRepository<FareRule, Long> {

    Optional<FareRule> findByBusCategoryAndActiveTrue(BusCategory busCategory);

    Optional<FareRule> findByBusCategory(BusCategory busCategory);
}
