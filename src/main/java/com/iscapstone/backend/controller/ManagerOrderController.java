package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.manager.DeliveryOrderResponse;
import com.iscapstone.backend.dto.manager.UpdateOrderStatusRequest;
import com.iscapstone.backend.entity.OrderStatus;
import com.iscapstone.backend.service.ManagerOperationsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/manager/orders")
@RequiredArgsConstructor
@Tag(name = "Manager Orders", description = "View, search, filter, and update delivery orders")
public class ManagerOrderController {

    private final ManagerOperationsService managerService;

    @GetMapping
    @Operation(summary = "List delivery orders with optional search and status filter")
    public ResponseEntity<ApiResponse<List<DeliveryOrderResponse>>> listOrders(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) OrderStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(managerService.listOrders(search, status)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update a delivery order's status")
    public ResponseEntity<ApiResponse<DeliveryOrderResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Order status updated",
                managerService.updateOrderStatus(id, request.status())));
    }
}
