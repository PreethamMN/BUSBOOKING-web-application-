package com.transitflow.service.transport;

import com.transitflow.domain.model.Route;
import com.transitflow.dto.BusStopForm;
import com.transitflow.dto.RouteForm;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.InvalidRouteException;
import com.transitflow.repository.RouteRepository;
import com.transitflow.service.report.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock
    private RouteRepository routeRepository;

    @Mock
    private AuditService auditService;

    private RouteService routeService;

    @BeforeEach
    void setUp() {
        routeService = new RouteService(routeRepository, auditService);
    }

    @Test
    @DisplayName("Identical source and destination throws InvalidRouteException")
    void createRoute_identicalSourceAndDestination_throwsException() {
        List<BusStopForm> stops = List.of(
                new BusStopForm("Stop 1", 1, BigDecimal.ZERO, 0, null, null),
                new BusStopForm("Stop 2", 2, new BigDecimal("100.00"), 120, null, null)
        );
        RouteForm form = new RouteForm("RT-SAME", "Bangalore", "Bangalore", new BigDecimal("100.00"), 120, stops);

        assertThatThrownBy(() -> routeService.createRoute(form, 1L))
                .isInstanceOf(InvalidRouteException.class)
                .hasMessageContaining("Source and destination cannot be identical");
    }

    @Test
    @DisplayName("Route with fewer than 2 stops throws InvalidRouteException")
    void createRoute_fewerThanTwoStops_throwsException() {
        List<BusStopForm> stops = List.of(
                new BusStopForm("Stop 1", 1, BigDecimal.ZERO, 0, null, null)
        );
        RouteForm form = new RouteForm("RT-ONE", "Bangalore", "Mysore", new BigDecimal("100.00"), 120, stops);

        assertThatThrownBy(() -> routeService.createRoute(form, 1L))
                .isInstanceOf(InvalidRouteException.class)
                .hasMessageContaining("at least 2 stops");
    }

    @Test
    @DisplayName("Non-contiguous stop order throws InvalidRouteException")
    void createRoute_nonContiguousStopOrder_throwsException() {
        List<BusStopForm> stops = List.of(
                new BusStopForm("Stop 1", 1, BigDecimal.ZERO, 0, null, null),
                new BusStopForm("Stop 3", 3, new BigDecimal("100.00"), 120, null, null) // skipped 2
        );
        RouteForm form = new RouteForm("RT-GAP", "Bangalore", "Mysore", new BigDecimal("100.00"), 120, stops);

        assertThatThrownBy(() -> routeService.createRoute(form, 1L))
                .isInstanceOf(InvalidRouteException.class)
                .hasMessageContaining("Stop order must be contiguous starting at 1");
    }

    @Test
    @DisplayName("Non-strictly increasing stop distances throw InvalidRouteException")
    void createRoute_nonIncreasingDistances_throwsException() {
        List<BusStopForm> stops = List.of(
                new BusStopForm("Stop 1", 1, BigDecimal.ZERO, 0, null, null),
                new BusStopForm("Stop 2", 2, new BigDecimal("60.00"), 60, null, null),
                new BusStopForm("Stop 3", 3, new BigDecimal("50.00"), 120, null, null) // 50 < 60
        );
        RouteForm form = new RouteForm("RT-BACK", "Bangalore", "Mysore", new BigDecimal("100.00"), 120, stops);

        assertThatThrownBy(() -> routeService.createRoute(form, 1L))
                .isInstanceOf(InvalidRouteException.class)
                .hasMessageContaining("Stop distances must strictly increase");
    }

    @Test
    @DisplayName("Final stop distance not matching total distance throws InvalidRouteException")
    void createRoute_finalStopDistanceMismatch_throwsException() {
        List<BusStopForm> stops = List.of(
                new BusStopForm("Stop 1", 1, BigDecimal.ZERO, 0, null, null),
                new BusStopForm("Stop 2", 2, new BigDecimal("90.00"), 120, null, null) // 90 != 100
        );
        RouteForm form = new RouteForm("RT-MISMATCH", "Bangalore", "Mysore", new BigDecimal("100.00"), 120, stops);

        assertThatThrownBy(() -> routeService.createRoute(form, 1L))
                .isInstanceOf(InvalidRouteException.class)
                .hasMessageContaining("Final stop distance");
    }

    @Test
    @DisplayName("Duplicate route code throws ConflictException")
    void createRoute_duplicateCode_throwsConflictException() {
        List<BusStopForm> stops = List.of(
                new BusStopForm("Stop 1", 1, BigDecimal.ZERO, 0, null, null),
                new BusStopForm("Stop 2", 2, new BigDecimal("100.00"), 120, null, null)
        );
        RouteForm form = new RouteForm("RT-DUP", "Bangalore", "Mysore", new BigDecimal("100.00"), 120, stops);
        when(routeRepository.existsByCode("RT-DUP")).thenReturn(true);

        assertThatThrownBy(() -> routeService.createRoute(form, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Route code already exists");
    }

    @Test
    @DisplayName("Valid route creation persists route and records audit log")
    void createRoute_valid_success() {
        List<BusStopForm> stops = List.of(
                new BusStopForm("Origin", 1, BigDecimal.ZERO, 0, 12.97, 77.59),
                new BusStopForm("Middle", 2, new BigDecimal("50.00"), 60, 12.50, 77.00),
                new BusStopForm("Destination", 3, new BigDecimal("100.00"), 120, 12.30, 76.65)
        );
        RouteForm form = new RouteForm("RT-OK", "Bangalore", "Mysore", new BigDecimal("100.00"), 120, stops);

        when(routeRepository.existsByCode("RT-OK")).thenReturn(false);
        when(routeRepository.save(any(Route.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Route created = routeService.createRoute(form, 1L);

        assertThat(created).isNotNull();
        assertThat(created.getStops()).hasSize(3);
        assertThat(created.getStops().getFirst().getStopName()).isEqualTo("Origin");
        assertThat(created.getStops().getLast().getStopName()).isEqualTo("Destination");

        verify(auditService).record(1L, "CREATE", "Route", created.getId(),
                "Created route RT-OK from Origin to Destination");
    }
}
