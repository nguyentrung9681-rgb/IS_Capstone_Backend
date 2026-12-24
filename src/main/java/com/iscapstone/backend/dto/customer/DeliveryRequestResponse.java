package com.iscapstone.backend.dto.customer;

import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.RequestStatus;
import java.time.Instant;
import java.util.UUID;

public record DeliveryRequestResponse(
        UUID id,
        String requestCode,
        String customerEmail,
        String recipientName,
        String recipientPhone,
        String deliveryAddress,
        double coordX,
        double coordY,
        String itemType,
        double weightKg,
        String dimensionsCm,
        String timeWindowStart,
        String timeWindowEnd,
        RequestStatus status,
        String rejectionReason,
        SimulationResultDto simulationResult,
        Instant createdAt,
        Instant updatedAt
) {
    public record SimulationResultDto(
            String planCode,
            String assignedDrone,
            String estimatedArrival,
            Double estimatedEnergyWh
    ) {}

    public static DeliveryRequestResponse from(DeliveryRequest r) {
        SimulationResultDto sim = r.getAssignedPlanCode() == null
                ? null
                : new SimulationResultDto(
                        r.getAssignedPlanCode(),
                        r.getAssignedDroneCode(),
                        r.getEstimatedArrival(),
                        r.getEstimatedEnergyWh()
                );

        return new DeliveryRequestResponse(
                r.getId(),
                r.getRequestCode(),
                r.getCustomer().getEmail(),
                r.getRecipientName(),
                r.getRecipientPhone(),
                r.getDeliveryAddress(),
                r.getCoordX(),
                r.getCoordY(),
                r.getItemType(),
                r.getWeightKg(),
                r.getDimensionsCm(),
                r.getTimeWindowStart(),
                r.getTimeWindowEnd(),
                r.getStatus(),
                r.getRejectionReason(),
                sim,
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }
}
