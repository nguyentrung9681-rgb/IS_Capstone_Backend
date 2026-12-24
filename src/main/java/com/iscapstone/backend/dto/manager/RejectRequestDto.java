package com.iscapstone.backend.dto.manager;

import jakarta.validation.constraints.Size;

public record RejectRequestDto(
        @Size(max = 500, message = "Rejection reason must not exceed 500 characters")
        String reason
) {
}
