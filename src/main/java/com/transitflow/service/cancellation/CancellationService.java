package com.transitflow.service.cancellation;

import com.transitflow.domain.model.Cancellation;
import com.transitflow.domain.model.CancellationRule;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.User;

import java.math.BigDecimal;
import java.util.List;

public interface CancellationService {

    CancellationQuote quote(String reference, User user);

    Cancellation cancel(String reference, String reason, User user);

    void cancelAllForTrip(Trip trip);

    List<CancellationRule> listRules();

    CancellationRule getRequiredRule(Long id);

    CancellationRule updateRule(Long id, BigDecimal refundPercentage, String description, boolean active, Long actorId);
}
