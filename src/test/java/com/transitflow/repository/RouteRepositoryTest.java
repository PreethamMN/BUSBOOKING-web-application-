package com.transitflow.repository;

import com.transitflow.domain.model.Route;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RouteRepositoryTest {

    @Autowired
    private RouteRepository routeRepository;

    @Test
    @DisplayName("Search routes by source and destination is case-insensitive")
    void findBySourceIgnoreCaseAndDestinationIgnoreCase_caseInsensitive() {
        Route route = new Route("RT-BLR-MYS", "Bangalore", "Mysore", new BigDecimal("145.00"), 180);
        routeRepository.save(route);

        List<Route> found = routeRepository.findBySourceIgnoreCaseAndDestinationIgnoreCase("bangalore", "MYSORE");

        assertThat(found).isNotEmpty();
        assertThat(found.getFirst().getCode()).isEqualTo("RT-BLR-MYS");
    }
}
