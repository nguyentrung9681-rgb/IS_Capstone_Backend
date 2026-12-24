package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.manager.CreateDroneRequest;
import com.iscapstone.backend.dto.manager.DroneResponse;
import com.iscapstone.backend.dto.manager.UpdateDroneStatusRequest;
import com.iscapstone.backend.service.ManagerOperationsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/manager/drones")
@RequiredArgsConstructor
@Tag(name = "Manager Drone Fleet", description = "View, add, and manage drone operational readiness")
public class ManagerDroneController {

    private final ManagerOperationsService managerService;

    @GetMapping
    @Operation(summary = "List all drones in the fleet")
    public ResponseEntity<ApiResponse<List<DroneResponse>>> listDrones() {
        return ResponseEntity.ok(ApiResponse.ok(managerService.listDrones()));
    }

    @PostMapping
    @Operation(summary = "Add a new drone to the fleet")
    public ResponseEntity<ApiResponse<DroneResponse>> addDrone(
            @Valid @RequestBody CreateDroneRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Drone added", managerService.addDrone(request)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update a drone's operational readiness status")
    public ResponseEntity<ApiResponse<DroneResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDroneStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Drone status updated",
                managerService.updateDroneStatus(id, request.status())));
    }
}
