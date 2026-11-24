package com.transitflow.service.fare;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.FareRule;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.FareRuleForm;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.FareRuleRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Default implementation orchestrating journey fare calculations, rule maintenance, and pricing breakdown.
 */
@Service
@Transactional
public class DefaultFareService implements FareService {

    private static final Logger log = LoggerFactory.getLogger(DefaultFareService.class);

    private final FareRuleRepository fareRuleRepository;
    private final FareStrategyFactory fareStrategyFactory;
    private final AuditService auditService;

    public DefaultFareService(FareRuleRepository fareRuleRepository,
                              FareStrategyFactory fareStrategyFactory,
                              AuditService auditService) {
        this.fareRuleRepository = fareRuleRepository;
        this.fareStrategyFactory = fareStrategyFactory;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public FareBreakdown quote(Trip trip, int seats) {
        BusCategory category = trip.getBus().getCategory();
        BigDecimal distance = trip.getRoute().getDistanceKm();
        return quote(distance, category, seats);
    }

    @Override
    @Transactional(readOnly = true)
    public FareBreakdown quote(BigDecimal distanceKm, BusCategory category, int seats) {
        FareRule rule = fareRuleRepository.findByBusCategoryAndActiveTrue(category)
                .orElseThrow(() -> new ResourceNotFoundException("Active fare rule not found for category: " + category));

        FareStrategy strategy = fareStrategyFactory.createStrategy(distanceKm, rule);
        FareContext context = new FareContext(distanceKm, category, seats, rule);
        return strategy.calculate(context);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FareRule> listAllRules() {
        return fareRuleRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public FareRule getRuleById(Long id) {
        return fareRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fare rule not found with ID: " + id));
    }

    @Override
    public FareRule updateRule(Long id, FareRuleForm form, Long actorUserId) {
        FareRule rule = getRuleById(id);
        rule.update(
                form.baseRatePerKm(),
                form.categoryMultiplier(),
                form.reservationFee(),
                form.minimumFare(),
                form.flatFareDistanceThresholdKm(),
                form.flatFareRate(),
                form.active()
        );
        FareRule saved = fareRuleRepository.save(rule);

        auditService.record(actorUserId, "UPDATE", "FareRule", saved.getId(),
                "Updated fare rule for category " + saved.getBusCategory());
        log.info("Fare rule updated for category {} by actor {}", saved.getBusCategory(), actorUserId);
        return saved;
    }
}
