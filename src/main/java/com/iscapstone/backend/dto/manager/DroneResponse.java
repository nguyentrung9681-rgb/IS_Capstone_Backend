package com.iscapstone.backend.dto.manager;

import com.iscapstone.backend.entity.Drone;
import com.iscapstone.backend.entity.DroneStatus;
import java.time.Instant;
import java.util.UUID;

public record DroneResponse(
        UUID id,
        String code,
        String name,
        double maxPayloadKg,
        double flightSpeedMs,
        double batteryCapacityWh,
        int batteryPercent,
        DroneStatus status,
        Instant updatedAt
) {
    public static DroneResponse from(Drone d) {
        return new DroneResponse(
                d.getId(),
                d.getCode(),
                d.getName(),
                d.getMaxPayloadKg(),
                d.getFlightSpeedMs(),
                d.getBatteryCapacityWh(),
                d.getBatteryPercent(),
                d.getStatus(),
                d.getUpdatedAt()
        );
    }
}
