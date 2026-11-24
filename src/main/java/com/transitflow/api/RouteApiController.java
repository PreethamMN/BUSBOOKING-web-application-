package com.transitflow.api;

import com.transitflow.domain.model.Route;
import com.transitflow.dto.RouteForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.RouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/routes")
@Tag(name = "Routes", description = "Bus routes and stops management")
public class RouteApiController {

    private final RouteService routeService;
    private final CurrentUserService currentUserService;

    public RouteApiController(RouteService routeService, CurrentUserService currentUserService) {
        this.routeService = routeService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "List all active routes or search by source/destination")
    public ResponseEntity<List<Route>> listRoutes(@RequestParam(value = "source", required = false) String source,
                                                  @RequestParam(value = "destination", required = false) String destination) {
        if (source != null && destination != null) {
            return ResponseEntity.ok(routeService.searchRoutes(source, destination));
        }
        return ResponseEntity.ok(routeService.listActiveRoutes());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
    @Operation(summary = "Create route with ordered stops (Admin only)")
    public ResponseEntity<Route> createRoute(@Valid @RequestBody RouteForm form) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        Route created = routeService.createRoute(form, actorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
