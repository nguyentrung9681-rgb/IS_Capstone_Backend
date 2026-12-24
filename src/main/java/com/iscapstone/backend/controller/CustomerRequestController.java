package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.customer.CreateDeliveryRequestDto;
import com.iscapstone.backend.dto.customer.DeliveryRequestResponse;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.security.CustomUserDetails;
import com.iscapstone.backend.service.CustomerRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer/requests")
@RequiredArgsConstructor
@Tag(name = "Customer Delivery Requests", description = "Create, view, and cancel delivery requests")
public class CustomerRequestController {

    private final CustomerRequestService customerRequestService;

    @PostMapping
    @Operation(summary = "Create and submit a new delivery request")
    public ResponseEntity<ApiResponse<DeliveryRequestResponse>> createRequest(
            @AuthenticationPrincipal CustomUserDetails customer,
            @Valid @RequestBody CreateDeliveryRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Delivery request submitted",
                        customerRequestService.createRequest(customer.getId(), request)));
    }

    @GetMapping
    @Operation(summary = "List submitted delivery requests for the current customer")
    public ResponseEntity<ApiResponse<List<DeliveryRequestResponse>>> listMyRequests(
            @AuthenticationPrincipal CustomUserDetails customer,
            @RequestParam(required = false) RequestStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(
                customerRequestService.listMyRequests(customer.getId(), status)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get details and processing/simulation results of a delivery request")
    public ResponseEntity<ApiResponse<DeliveryRequestResponse>> getMyRequest(
            @AuthenticationPrincipal CustomUserDetails customer,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                customerRequestService.getMyRequest(customer.getId(), id)));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending delivery request before approval or planning")
    public ResponseEntity<ApiResponse<DeliveryRequestResponse>> cancelMyRequest(
            @AuthenticationPrincipal CustomUserDetails customer,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Delivery request cancelled",
                customerRequestService.cancelMyRequest(customer.getId(), id)));
    }
}
