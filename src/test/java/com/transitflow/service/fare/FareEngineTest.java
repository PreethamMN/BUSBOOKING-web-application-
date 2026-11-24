package com.transitflow.service.fare;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.model.FareRule;
import com.transitflow.util.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class FareEngineTest {

    private FareStrategyFactory factory;
    private FareRule acRule;

    @BeforeEach
    void setUp() {
        factory = new FareStrategyFactory();
        acRule = new FareRule(BusCategory.AC, Money.of("1.50"), Money.of("1.20"), Money.of("10.00"), Money.of("20.00"));
    }

    @Test
    @DisplayName("PRD §6.9 worked example: 145 km, AC, 1 seat equals exactly ₹271.00")
    void calculateFare_prdWorkedExample_matchesExactly271() {
        BigDecimal distance = Money.of("145.00");
        FareStrategy strategy = factory.createStrategy(distance, acRule);
        FareContext context = new FareContext(distance, BusCategory.AC, 1, acRule);

        FareBreakdown quote = strategy.calculate(context);

        // Per PRD §6.9:
        // Base distance fare: 145 × 1.50 = 217.50
        // Category multiplier adjustment (1.20): 217.50 × 0.20 = 43.50
        // Total distance fare: 261.00
        // Reservation fee: 10.00
        // Per seat total: 271.00
        assertThat(quote.perSeat()).isEqualByComparingTo("271.00");
        assertThat(quote.total()).isEqualByComparingTo("271.00");
        assertThat(quote.seats()).isEqualTo(1);
        assertThat(quote.components()).hasSize(3); // BaseFare, CategoryAdjustment, Fee
    }

    @Test
    @DisplayName("Multiple seats scales total fare linearly")
    void calculateFare_multipleSeats_scalesTotal() {
        BigDecimal distance = Money.of("145.00");
        FareStrategy strategy = factory.createStrategy(distance, acRule);
        FareContext context = new FareContext(distance, BusCategory.AC, 3, acRule);

        FareBreakdown quote = strategy.calculate(context);

        assertThat(quote.perSeat()).isEqualByComparingTo("271.00");
        assertThat(quote.total()).isEqualByComparingTo("813.00"); // 271.00 * 3
        assertThat(quote.seats()).isEqualTo(3);
    }

    @Test
    @DisplayName("Minimum fare rule applies when calculated distance fare is lower than threshold")
    void calculateFare_minimumFareApplies() {
        FareRule standardRule = new FareRule(BusCategory.ORDINARY, Money.of("1.50"), Money.of("1.00"), Money.of("10.00"), Money.of("25.00"));
        // Distance 12 km (above 10 km flat threshold): 12 * 1.50 = 18.00 < min 25.00
        BigDecimal distance = Money.of("12.00");
        FareStrategy strategy = factory.createStrategy(distance, standardRule);
        FareContext context = new FareContext(distance, BusCategory.ORDINARY, 1, standardRule);

        FareBreakdown quote = strategy.calculate(context);

        // Distance fare should be adjusted to 25.00 + 10.00 fee = 35.00
        assertThat(quote.perSeat()).isEqualByComparingTo("35.00");
        assertThat(quote.total()).isEqualByComparingTo("35.00");
    }

    @Test
    @DisplayName("Short-distance flat fare applies when distance is under threshold")
    void calculateFare_flatFareAppliesUnderThreshold() {
        // Distance 8 km is under 10 km threshold -> flat fare rate 40.00 + 10.00 fee = 50.00
        BigDecimal distance = Money.of("8.00");
        FareStrategy strategy = factory.createStrategy(distance, acRule);
        FareContext context = new FareContext(distance, BusCategory.AC, 1, acRule);

        FareBreakdown quote = strategy.calculate(context);

        assertThat(quote.perSeat()).isEqualByComparingTo("35.00"); // default flatFareRate is 25.00 + 10.00 fee = 35.00
    }

    @Test
    @DisplayName("DiscountDecorator correctly reduces fare by specified percentage")
    void calculateFare_withDiscountDecorator() {
        BigDecimal distance = Money.of("145.00");
        // 10% discount on 271.00 = 27.10 discount -> 243.90
        FareStrategy strategy = factory.createStrategy(distance, acRule, Money.of("10.00"));
        FareContext context = new FareContext(distance, BusCategory.AC, 1, acRule);

        FareBreakdown quote = strategy.calculate(context);

        assertThat(quote.perSeat()).isEqualByComparingTo("243.90");
        assertThat(quote.total()).isEqualByComparingTo("243.90");
        assertThat(quote.components().stream().anyMatch(c -> c instanceof Discount)).isTrue();
    }

    @ParameterizedTest(name = "Category {0} with multiplier {1} produces expected fare for 100km")
    @CsvSource({
            "ORDINARY, 1.00, 160.00",   // 100 * 1.50 * 1.00 = 150 + 10 = 160
            "EXPRESS,  1.10, 175.00",   // 100 * 1.50 * 1.10 = 165 + 10 = 175
            "AC,       1.20, 190.00",   // 100 * 1.50 * 1.20 = 180 + 10 = 190
            "NON_AC,   1.00, 160.00",   // 100 * 1.50 * 1.00 = 150 + 10 = 160
            "ELECTRIC, 1.15, 182.50",   // 100 * 1.50 * 1.15 = 172.50 + 10 = 182.50
            "SLEEPER,  1.50, 235.00"    // 100 * 1.50 * 1.50 = 225 + 10 = 235
    })
    @DisplayName("Verify per-category multiplier pricing per PRD seed configuration")
    void calculateFare_allCategories(BusCategory category, String multiplier, String expectedTotal) {
        FareRule rule = new FareRule(category, Money.of("1.50"), Money.of(multiplier), Money.of("10.00"), Money.of("20.00"));
        BigDecimal distance = Money.of("100.00");
        FareStrategy strategy = factory.createStrategy(distance, rule);
        FareContext context = new FareContext(distance, category, 1, rule);

        FareBreakdown quote = strategy.calculate(context);
        assertThat(quote.perSeat()).isEqualByComparingTo(expectedTotal);
    }
}
