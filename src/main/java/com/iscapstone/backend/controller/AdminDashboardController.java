package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.admin.AdminDashboardResponse;
import com.iscapstone.backend.service.AdminConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
@Tag(name = "Admin Dashboard", description = "System summary for Admin")
public class AdminDashboardController {

    private final AdminConfigService adminConfigService;

    @GetMapping
    @Operation(summary = "Get Admin dashboard summary (users, drones, config, recent changes)")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminConfigService.getDashboard()));
    }
}
