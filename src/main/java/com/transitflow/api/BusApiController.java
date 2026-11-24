package com.transitflow.api;

import com.transitflow.domain.model.Bus;
import com.transitflow.dto.BusForm;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.transport.BusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/buses")
@Tag(name = "Buses", description = "Bus fleet management endpoints")
public class BusApiController {

    private final BusService busService;
    private final CurrentUserService currentUserService;

    public BusApiController(BusService busService, CurrentUserService currentUserService) {
        this.busService = busService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "List all buses in fleet")
    public ResponseEntity<List<Bus>> listBuses() {
        return ResponseEntity.ok(busService.listAllBuses());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
    @Operation(summary = "Register new bus (Admin only)")
    public ResponseEntity<Bus> createBus(@Valid @RequestBody BusForm form) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        Bus created = busService.createBus(form, actorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TRANSPORT_ADMIN')")
    @Operation(summary = "Update bus specifications (Admin only)")
    public ResponseEntity<Bus> updateBus(@PathVariable("id") Long id, @Valid @RequestBody BusForm form) {
        Long actorId = currentUserService.getRequiredCurrentUserId();
        Bus updated = busService.updateBus(id, form, actorId);
        return ResponseEntity.ok(updated);
    }
}
