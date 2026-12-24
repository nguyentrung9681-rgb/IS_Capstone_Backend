package com.iscapstone.backend.dto.manager;

import com.iscapstone.backend.entity.DeliveryOrder;
import com.iscapstone.backend.entity.OrderSource;
import com.iscapstone.backend.entity.OrderStatus;
import java.time.Instant;
import java.util.UUID;

public record DeliveryOrderResponse(
        UUID id,
        String orderCode,
        OrderSource source,
        UUID requestId,
        String requestCode,
        String recipientName,
        String deliveryAddress,
        double coordX,
        double coordY,
        double weightKg,
        String timeWindowStart,
        String timeWindowEnd,
        OrderStatus status,
        String assignedDroneCode,
        Instant createdAt,
        Instant updatedAt
) {
    public static DeliveryOrderResponse from(DeliveryOrder o) {
        return new DeliveryOrderResponse(
                o.getId(),
                o.getOrderCode(),
                o.getSource(),
                o.getRequest() != null ? o.getRequest().getId() : null,
                o.getRequest() != null ? o.getRequest().getRequestCode() : null,
                o.getRecipientName(),
                o.getDeliveryAddress(),
                o.getCoordX(),
                o.getCoordY(),
                o.getWeightKg(),
                o.getTimeWindowStart(),
                o.getTimeWindowEnd(),
                o.getStatus(),
                o.getAssignedDroneCode(),
                o.getCreatedAt(),
                o.getUpdatedAt()
        );
    }
}
