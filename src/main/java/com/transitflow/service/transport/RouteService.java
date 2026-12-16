package com.transitflow.service.transport;

import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Route;
import com.transitflow.dto.BusStopForm;
import com.transitflow.dto.RouteForm;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.InvalidRouteException;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.RouteRepository;
import com.transitflow.service.report.AuditService;
import com.transitflow.util.CitySearchMatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Service managing routes, intermediate ordered stops, and route validation.
 * Demonstrates OOP Aggregation, Java 21 Sequenced Collections (getFirst() / getLast()), and Business Invariant Protection.
 */
@Service
@Transactional
public class RouteService {

    private static final Logger log = LoggerFactory.getLogger(RouteService.class);

    private final RouteRepository routeRepository;
    private final AuditService auditService;

    public RouteService(RouteRepository routeRepository, AuditService auditService) {
        this.routeRepository = routeRepository;
        this.auditService = auditService;
    }

    /**
     * Creates a new route with its ordered stops in a single atomic transaction.
     * OOP Concept: Aggregation validation and invariant enforcement.
     */
    public Route createRoute(RouteForm form, Long actorUserId) {
        if (routeRepository.existsByCode(form.code())) {
            throw new ConflictException("Route code already exists: " + form.code());
        }

        validateRouteForm(form);

        Route route = new Route(form.code(), form.source(), form.destination(), form.distanceKm(), form.estDurationMinutes());

        for (BusStopForm stopForm : form.stops()) {
            BusStop stop = new BusStop(
                    stopForm.stopName(),
                    stopForm.stopOrder(),
                    stopForm.distanceFromSourceKm(),
                    stopForm.minutesFromDeparture(),
                    stopForm.latitude(),
                    stopForm.longitude()
            );
            route.addStop(stop);
        }

        Route saved = routeRepository.save(route);

        // Demonstrating Java 21 Sequenced Collections: getFirst() and getLast()
        String originName = saved.getStops().getFirst().getStopName();
        String finalName = saved.getStops().getLast().getStopName();

        auditService.record(actorUserId, "CREATE", "Route", saved.getId(),
                "Created route " + saved.getCode() + " from " + originName + " to " + finalName);
        log.info("Created route: {} from {} to {} with {} stops", saved.getCode(), originName, finalName, saved.getStops().size());
        return saved;
    }

    /**
     * Updates route details and synchronizes all intermediate stops.
     */
    public Route updateRoute(Long id, RouteForm form, Long actorUserId) {
        Route route = getRouteById(id);

        if (!route.getCode().equalsIgnoreCase(form.code()) && routeRepository.existsByCode(form.code())) {
            throw new ConflictException("Route code already exists: " + form.code());
        }

        validateRouteForm(form);

        route.updateDetails(form.source(), form.destination(), form.distanceKm(), form.estDurationMinutes());
        route.clearStops();

        for (BusStopForm stopForm : form.stops()) {
            BusStop stop = new BusStop(
                    stopForm.stopName(),
                    stopForm.stopOrder(),
                    stopForm.distanceFromSourceKm(),
                    stopForm.minutesFromDeparture(),
                    stopForm.latitude(),
                    stopForm.longitude()
            );
            route.addStop(stop);
        }

        Route updated = routeRepository.save(route);
        auditService.record(actorUserId, "UPDATE", "Route", updated.getId(),
                "Updated route " + updated.getCode() + " with " + updated.getStops().size() + " stops");
        log.info("Updated route ID: {}", id);
        return updated;
    }

    /**
     * Deactivates a route.
     */
    public void deactivateRoute(Long id, Long actorUserId) {
        Route route = getRouteById(id);
        route.deactivate();
        routeRepository.save(route);
        auditService.record(actorUserId, "DEACTIVATE", "Route", id, "Deactivated route " + route.getCode());
        log.info("Deactivated route ID: {}", id);
    }

    /**
     * Activates a route.
     */
    public void activateRoute(Long id, Long actorUserId) {
        Route route = getRouteById(id);
        route.activate();
        routeRepository.save(route);
        auditService.record(actorUserId, "ACTIVATE", "Route", id, "Activated route " + route.getCode());
        log.info("Activated route ID: {}", id);
    }

    @Transactional(readOnly = true)
    public Route getRouteById(Long id) {
        return routeRepository.findByIdWithStops(id)
                .or(() -> routeRepository.findById(id))
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Route> listAllRoutes() {
        return routeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Route> listActiveRoutes() {
        return routeRepository.findByActiveTrueWithStops();
    }

    @Transactional(readOnly = true)
    public List<Route> searchRoutes(String source, String destination) {
        if (source == null || source.isBlank() || destination == null || destination.isBlank()) {
            return listActiveRoutes();
        }
        String trimmedSource = source.trim();
        String trimmedDestination = destination.trim();

        Set<Route> matched = new LinkedHashSet<>(
                routeRepository.findBySourceAndDestinationWithStops(trimmedSource, trimmedDestination)
        );
        for (Route activeRoute : listActiveRoutes()) {
            if (CitySearchMatcher.matchesRouteOrStops(activeRoute, trimmedSource, trimmedDestination)) {
                matched.add(activeRoute);
            }
        }
        return List.copyOf(matched);
    }

    @Transactional(readOnly = true)
    public List<String> listKnownLocations() {
        Set<String> locations = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Route route : listActiveRoutes()) {
            locations.add(route.getSource());
            locations.add(route.getDestination());
            if (route.getStops() != null) {
                route.getStops().forEach(stop -> locations.add(stop.getStopName()));
            }
        }
        return List.copyOf(locations);
    }

    /**
     * Validates business invariants for a Route and its BusStops per PRD §6.4.
     */
    private void validateRouteForm(RouteForm form) {
        if (form.source() == null || form.destination() == null
                || form.source().trim().equalsIgnoreCase(form.destination().trim())) {
            throw new InvalidRouteException("Source and destination cannot be identical");
        }

        List<BusStopForm> stops = form.stops();
        if (stops == null || stops.size() < 2) {
            throw new InvalidRouteException("A route must have at least 2 stops (origin and destination)");
        }

        // Sort stops by stopOrder
        List<BusStopForm> sortedStops = stops.stream()
                .sorted(Comparator.comparingInt(BusStopForm::stopOrder))
                .toList();

        // 1. Check contiguous ordering 1..n
        for (int i = 0; i < sortedStops.size(); i++) {
            int expectedOrder = i + 1;
            if (sortedStops.get(i).stopOrder() != expectedOrder) {
                throw new InvalidRouteException("Stop order must be contiguous starting at 1. Found: " + sortedStops.get(i).stopOrder() + " at index " + expectedOrder);
            }
        }

        // 2. Check strictly increasing distances
        for (int i = 0; i < sortedStops.size() - 1; i++) {
            BigDecimal currentDist = sortedStops.get(i).distanceFromSourceKm();
            BigDecimal nextDist = sortedStops.get(i + 1).distanceFromSourceKm();
            if (currentDist.compareTo(nextDist) >= 0) {
                throw new InvalidRouteException("Stop distances must strictly increase along the route. Stop "
                        + sortedStops.get(i).stopName() + " (" + currentDist + " km) >= "
                        + sortedStops.get(i + 1).stopName() + " (" + nextDist + " km)");
            }
        }

        // 3. Check final stop distance equals route distance
        BigDecimal finalStopDistance = sortedStops.getLast().distanceFromSourceKm();
        if (finalStopDistance.compareTo(form.distanceKm()) != 0) {
            throw new InvalidRouteException("Final stop distance (" + finalStopDistance + " km) must equal the total route distance (" + form.distanceKm() + " km)");
        }
    }
}
