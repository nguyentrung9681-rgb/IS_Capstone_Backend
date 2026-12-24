package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.admin.ConfigChangeHistoryResponse;
import com.iscapstone.backend.dto.admin.SystemConfigResponse;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.BatteryConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.DepotConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.DroneConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.EnergyConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.RulesConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.WeatherConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.WeightsConfigDto;
import com.iscapstone.backend.security.CustomUserDetails;
import com.iscapstone.backend.service.AdminConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/config")
@RequiredArgsConstructor
@Tag(name = "Admin System Configuration", description = "Configure DSS parameters, depot, rules, and view change history")
public class AdminConfigController {

    private final AdminConfigService adminConfigService;

    @GetMapping
    @Operation(summary = "Get current system configuration")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> getConfig() {
        return ResponseEntity.ok(ApiResponse.ok(adminConfigService.getConfig()));
    }

    @PutMapping("/drone")
    @Operation(summary = "Update default drone parameters")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> updateDrone(
            @Valid @RequestBody DroneConfigDto request,
            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(ApiResponse.ok("Drone configuration updated",
                adminConfigService.updateDroneConfig(request, admin.getEmail())));
    }

    @PutMapping("/energy")
    @Operation(summary = "Update energy-consumption model parameters")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> updateEnergy(
            @Valid @RequestBody EnergyConfigDto request,
            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(ApiResponse.ok("Energy configuration updated",
                adminConfigService.updateEnergyConfig(request, admin.getEmail())));
    }

    @PutMapping("/battery")
    @Operation(summary = "Update battery constraints and minimum reserve")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> updateBattery(
            @Valid @RequestBody BatteryConfigDto request,
            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(ApiResponse.ok("Battery configuration updated",
                adminConfigService.updateBatteryConfig(request, admin.getEmail())));
    }

    @PutMapping("/weather")
    @Operation(summary = "Update simulation weather parameters")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> updateWeather(
            @Valid @RequestBody WeatherConfigDto request,
            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(ApiResponse.ok("Weather configuration updated",
                adminConfigService.updateWeatherConfig(request, admin.getEmail())));
    }

    @PutMapping("/weights")
    @Operation(summary = "Update DSS decision weights")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> updateWeights(
            @Valid @RequestBody WeightsConfigDto request,
            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(ApiResponse.ok("Decision weights updated",
                adminConfigService.updateWeightsConfig(request, admin.getEmail())));
    }

    @PutMapping("/rules")
    @Operation(summary = "Update delivery rules")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> updateRules(
            @Valid @RequestBody RulesConfigDto request,
            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(ApiResponse.ok("Delivery rules updated",
                adminConfigService.updateRulesConfig(request, admin.getEmail())));
    }

    @PutMapping("/depot")
    @Operation(summary = "Update default distribution center (depot)")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> updateDepot(
            @Valid @RequestBody DepotConfigDto request,
            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(ApiResponse.ok("Depot configuration updated",
                adminConfigService.updateDepotConfig(request, admin.getEmail())));
    }

    @GetMapping("/history")
    @Operation(summary = "View configuration change history")
    public ResponseEntity<ApiResponse<List<ConfigChangeHistoryResponse>>> getHistory() {
        return ResponseEntity.ok(ApiResponse.ok(adminConfigService.getConfigHistory()));
    }
}
