package com.iscapstone.backend.dto.manager;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDroneRequest(
        @NotBlank(message = "Drone code is required")
        @Size(max = 30)
        String code,

        @NotBlank(message = "Drone name is required")
        @Size(max = 100)
        String name,

        @DecimalMin(value = "0.5", message = "maxPayloadKg must be >= 0.5")
        double maxPayloadKg,

        @DecimalMin(value = "1.0", message = "flightSpeedMs must be >= 1.0")
        double flightSpeedMs,

        @DecimalMin(value = "50.0", message = "batteryCapacityWh must be >= 50")
        double batteryCapacityWh,

        @Min(0) @Max(100)
        Integer batteryPercent
) {
}
