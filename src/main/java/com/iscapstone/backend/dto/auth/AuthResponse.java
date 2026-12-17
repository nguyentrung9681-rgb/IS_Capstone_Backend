package com.iscapstone.backend.dto.auth;

import com.iscapstone.backend.dto.profile.UserProfileResponse;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserProfileResponse user
) {
}
