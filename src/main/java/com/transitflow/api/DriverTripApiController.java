package com.transitflow.api;

import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.User;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.TripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/driver/trips")
@PreAuthorize("hasRole('DRIVER')")
@Tag(name = "Driver Trips API", description = "Endpoints for driver assigned trip viewing and status transitions")
public class DriverTripApiController {

    private final TripService tripService;
    private final CurrentUserService currentUserService;

    public DriverTripApiController(TripService tripService, CurrentUserService currentUserService) {
        this.tripService = tripService;
        this.currentUserService = currentUserService;
    }

    public record DriverTripResponse(
            Long id,
            String routeCode,
            String source,
            String destination,
            String busRegistration,
            LocalDate tripDate,
            LocalDateTime departureAt,
            LocalDateTime arrivalAt,
            TripStatus status
    ) {
        public static DriverTripResponse fromEntity(Trip trip) {
            return new DriverTripResponse(
                    trip.getId(),
                    trip.getRoute().getCode(),
                    trip.getRoute().getSource(),
                    trip.getRoute().getDestination(),
                    trip.getBus().getRegistrationNumber(),
                    trip.getTripDate(),
                    trip.getDepartureAt(),
                    trip.getArrivalAt(),
                    trip.getStatus()
            );
        }
    }

    public record UpdateTripStatusRequest(
            @NotNull(message = "Target status is required")
            TripStatus status
    ) {}

    @GetMapping
    @Operation(summary = "Get upcoming assigned trips for authenticated driver")
    public ResponseEntity<List<DriverTripResponse>> getDriverTrips() {
        User user = currentUserService.getRequiredCurrentUser();
        List<Trip> trips = tripService.listUpcomingDriverTrips(user.getId());
        List<DriverTripResponse> response = trips.stream().map(DriverTripResponse::fromEntity).toList();
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update status of an assigned trip")
    public ResponseEntity<DriverTripResponse> updateTripStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateTripStatusRequest request) {
        User user = currentUserService.getRequiredCurrentUser();
        Trip updated = tripService.changeDriverTripStatus(id, request.status(), user.getId());
        return ResponseEntity.ok(DriverTripResponse.fromEntity(updated));
    }
}
