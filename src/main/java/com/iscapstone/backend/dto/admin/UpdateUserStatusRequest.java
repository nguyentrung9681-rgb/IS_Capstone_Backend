package com.iscapstone.backend.dto.admin;

import com.iscapstone.backend.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "Status is required")
        AccountStatus status
) {
}
