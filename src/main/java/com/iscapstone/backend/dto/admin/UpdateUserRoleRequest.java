package com.iscapstone.backend.dto.admin;

import com.iscapstone.backend.entity.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "Role is required")
        Role role
) {
}
