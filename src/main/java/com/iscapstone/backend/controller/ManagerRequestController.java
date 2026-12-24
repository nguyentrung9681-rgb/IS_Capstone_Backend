package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.customer.DeliveryRequestResponse;
import com.iscapstone.backend.dto.manager.DeliveryOrderResponse;
import com.iscapstone.backend.dto.manager.RejectRequestDto;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.service.ManagerOperationsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/manager/requests")
@RequiredArgsConstructor
@Tag(name = "Manager Request Approval", description = "View, validate, approve, or reject customer delivery requests")
public class ManagerRequestController {

    private final ManagerOperationsService managerService;

    @GetMapping
    @Operation(summary = "List customer delivery requests with optional status filter")
    public ResponseEntity<ApiResponse<List<DeliveryRequestResponse>>> listRequests(
            @RequestParam(required = false) RequestStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(managerService.listRequests(status)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a pending delivery request and create a delivery order")
    public ResponseEntity<ApiResponse<DeliveryOrderResponse>> approveRequest(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Delivery request approved",
                managerService.approveRequest(id)));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a pending delivery request with a reason")
    public ResponseEntity<ApiResponse<DeliveryRequestResponse>> rejectRequest(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) RejectRequestDto request) {
        String reason = request != null ? request.reason() : null;
        return ResponseEntity.ok(ApiResponse.ok("Delivery request rejected",
                managerService.rejectRequest(id, reason)));
    }
}
