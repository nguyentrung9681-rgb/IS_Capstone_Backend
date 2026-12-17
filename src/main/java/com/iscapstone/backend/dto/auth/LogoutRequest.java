package com.iscapstone.backend.dto.auth;

public record LogoutRequest(
        String refreshToken
) {
}
