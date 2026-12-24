package com.iscapstone.backend.dto.manager;

import com.iscapstone.backend.entity.DroneStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateDroneStatusRequest(
        @NotNull(message = "Drone status is required")
        DroneStatus status
) {
}
