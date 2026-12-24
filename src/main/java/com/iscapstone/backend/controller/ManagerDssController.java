package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.dss.DssDtos.DeliveryPlanResponse;
import com.iscapstone.backend.dto.dss.DssDtos.DssComparisonResponse;
import com.iscapstone.backend.dto.dss.DssDtos.DssRunRequest;
import com.iscapstone.backend.security.CustomUserDetails;
import com.iscapstone.backend.service.DssService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/manager/dss")
@RequiredArgsConstructor
@Tag(name = "Manager DSS & Simulation", description = "Run Nearest Neighbor & Energy-Aware Heuristic, compare plans, select & export")
public class ManagerDssController {

    private final DssService dssService;

    @PostMapping("/simulate")
    @Operation(summary = "Run Nearest Neighbor and Energy-Aware Heuristic simulation and compare plans")
    public ResponseEntity<ApiResponse<DssComparisonResponse>> simulate(
            @Valid @RequestBody DssRunRequest request,
            @AuthenticationPrincipal CustomUserDetails manager) {
        return ResponseEntity.ok(ApiResponse.ok("Simulation completed",
                dssService.simulateAndCompare(request, manager.getEmail())));
    }

    @GetMapping("/plans")
    @Operation(summary = "List generated delivery plans")
    public ResponseEntity<ApiResponse<List<DeliveryPlanResponse>>> listPlans() {
        return ResponseEntity.ok(ApiResponse.ok(dssService.listPlans()));
    }

    @GetMapping("/plans/{id}")
    @Operation(summary = "Get detailed route visualization & simulation metrics for a plan")
    public ResponseEntity<ApiResponse<DeliveryPlanResponse>> getPlan(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(dssService.getPlan(id)));
    }

    @PostMapping("/plans/{id}/select")
    @Operation(summary = "Select a delivery plan, assign drones to orders, and notify customers")
    public ResponseEntity<ApiResponse<DeliveryPlanResponse>> selectPlan(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Delivery plan selected and applied",
                dssService.selectPlan(id)));
    }

    @GetMapping(value = "/export", produces = "text/csv")
    @Operation(summary = "Export comparative performance report as CSV")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam UUID nnPlanId,
            @RequestParam UUID eaPlanId) {
        String csv = dssService.exportComparisonCsv(nnPlanId, eaPlanId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=dss-comparison.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
