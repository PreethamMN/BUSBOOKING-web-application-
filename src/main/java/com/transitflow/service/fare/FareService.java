package com.transitflow.service.fare;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.FareRule;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.FareRuleForm;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service contract orchestrating journey fare calculations, rule maintenance, and pricing breakdown.
 */
public interface FareService {

    FareBreakdown quote(Trip trip, int seats);

    FareBreakdown quote(BigDecimal distanceKm, BusCategory category, int seats);

    List<FareRule> listAllRules();

    FareRule getRuleById(Long id);

    FareRule updateRule(Long id, FareRuleForm form, Long actorUserId);
}
