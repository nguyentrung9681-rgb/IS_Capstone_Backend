package com.iscapstone.backend.dto.customer;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateDeliveryRequestDto(
        @NotBlank(message = "Recipient name is required")
        @Size(max = 120)
        String recipientName,

        @NotBlank(message = "Recipient phone is required")
        @Size(max = 30)
        String recipientPhone,

        @NotBlank(message = "Delivery address is required")
        @Size(max = 255)
        String deliveryAddress,

        @DecimalMin(value = "0.0", message = "coordX must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "coordX must be between 0 and 100")
        double coordX,

        @DecimalMin(value = "0.0", message = "coordY must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "coordY must be between 0 and 100")
        double coordY,

        @NotBlank(message = "Item type is required")
        @Size(max = 100)
        String itemType,

        @DecimalMin(value = "0.05", message = "Weight must be greater than 0")
        double weightKg,

        @NotBlank(message = "Dimensions are required")
        @Size(max = 60)
        String dimensionsCm,

        @NotBlank(message = "Time window start is required")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "timeWindowStart must be in HH:mm format")
        String timeWindowStart,

        @NotBlank(message = "Time window end is required")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "timeWindowEnd must be in HH:mm format")
        String timeWindowEnd
) {
}
