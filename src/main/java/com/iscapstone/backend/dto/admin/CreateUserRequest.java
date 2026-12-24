package com.iscapstone.backend.dto.admin;

import com.iscapstone.backend.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 150)
        String email,

        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password,

        @NotBlank(message = "Full name is required")
        @Size(max = 120)
        String fullName,

        @Size(max = 30)
        String phone,

        @Size(max = 255)
        String address,

        @NotNull(message = "Role is required")
        Role role
) {
}
