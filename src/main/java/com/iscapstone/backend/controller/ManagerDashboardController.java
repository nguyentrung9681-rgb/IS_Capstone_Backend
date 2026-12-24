package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.dss.DssDtos.ManagerDashboardResponse;
import com.iscapstone.backend.service.DssService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/manager/dashboard")
@RequiredArgsConstructor
@Tag(name = "Manager Dashboard", description = "Summary of requests, orders, drones, and simulation plans")
public class ManagerDashboardController {

    private final DssService dssService;

    @GetMapping
    @Operation(summary = "Get Manager dashboard summary")
    public ResponseEntity<ApiResponse<ManagerDashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dssService.getManagerDashboard()));
    }
}
