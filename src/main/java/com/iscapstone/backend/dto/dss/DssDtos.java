package com.iscapstone.backend.dto.dss;

import com.iscapstone.backend.entity.AlgorithmType;
import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DssDtos {
    private DssDtos() {}

    public record DssRunRequest(
            String scenarioName,
            @NotEmpty(message = "At least one drone must be selected") List<UUID> droneIds,
            @NotEmpty(message = "At least one order must be selected") List<UUID> orderIds,
            String weatherCondition
    ) {}

    public record RouteStopDto(
            UUID orderId,
            String orderCode,
            String recipientName,
            double coordX,
            double coordY,
            double weightKg,
            int legDistanceM,
            double legEnergyWh,
            String eta,
            boolean onTime
    ) {}

    public record DroneRouteDto(
            UUID droneId,
            String droneCode,
            String droneName,
            double totalLoadKg,
            double routeEnergyWh,
            double remainingBatteryPct,
            int completionMin,
            List<RouteStopDto> stops
    ) {}

    public record ConstraintCheckDto(
            boolean payloadOk,
            boolean batteryOk,
            boolean reserveOk,
            boolean timeWindowOk
    ) {}

    public record DeliveryPlanResponse(
            UUID id,
            String planCode,
            String scenarioName,
            AlgorithmType algorithm,
            String weatherCondition,
            String depotName,
            double depotCoordX,
            double depotCoordY,
            int servedOrders,
            int totalOrders,
            int unservedOrders,
            int completionTimeMin,
            int onTimeRate,
            double totalEnergyWh,
            double dssScore,
            ConstraintCheckDto constraints,
            List<DroneRouteDto> routes,
            boolean selected,
            String createdBy,
            Instant createdAt
    ) {}

    public record DssComparisonResponse(
            DeliveryPlanResponse nearestNeighbor,
            DeliveryPlanResponse energyAware
    ) {}

    public record ManagerDashboardResponse(
            long pendingRequests,
            long readyOrders,
            long plannedOrders,
            long totalDrones,
            long availableDrones,
            List<DeliveryPlanResponse> recentPlans
    ) {}
}
