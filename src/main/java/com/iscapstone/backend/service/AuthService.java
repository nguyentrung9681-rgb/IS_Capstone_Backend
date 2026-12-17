package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.auth.AuthResponse;
import com.iscapstone.backend.dto.auth.LoginRequest;
import com.iscapstone.backend.dto.auth.LogoutRequest;
import com.iscapstone.backend.dto.auth.RefreshTokenRequest;
import com.iscapstone.backend.dto.auth.RegisterRequest;
import com.iscapstone.backend.dto.profile.UserProfileResponse;
import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.RefreshToken;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.RefreshTokenRepository;
import com.iscapstone.backend.repository.UserRepository;
import com.iscapstone.backend.security.CustomUserDetails;
import com.iscapstone.backend.security.JwtService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Invalid email or password");
        }

        if (user.getStatus() == AccountStatus.LOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED",
                    "Your account has been locked. Please contact an administrator.");
        }

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse registerCustomer(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS",
                    "An account with this email already exists");
        }

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .phone(trimToNull(request.phone()))
                .address(trimToNull(request.address()))
                .role(Role.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();

        User saved = userRepository.save(user);
        return issueTokens(saved);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String rawToken = request.refreshToken().trim();
        if (!jwtService.isValidRefreshToken(rawToken)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                    "Invalid or expired refresh token");
        }

        RefreshToken storedToken = refreshTokenRepository.findByToken(rawToken)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                        "Refresh token not found"));

        if (storedToken.isRevoked() || storedToken.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REVOKED",
                    "Refresh token has been revoked or expired");
        }

        User user = storedToken.getUser();
        if (user.getStatus() == AccountStatus.LOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED",
                    "Your account has been locked. Please contact an administrator.");
        }

        // Rotate refresh token: revoke the used one and issue a fresh pair
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        return issueTokens(user);
    }

    @Transactional
    public void logout(CustomUserDetails currentUser, LogoutRequest request) {
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));

        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            refreshTokenRepository.findByToken(request.refreshToken().trim())
                    .filter(rt -> rt.getUser().getId().equals(user.getId()))
                    .ifPresent(rt -> {
                        rt.setRevoked(true);
                        refreshTokenRepository.save(rt);
                    });
        } else {
            refreshTokenRepository.revokeAllByUser(user);
        }
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenValue = jwtService.generateRefreshToken(user);

        RefreshToken refreshToken = RefreshToken.builder()
                .token(refreshTokenValue)
                .user(user)
                .expiresAt(jwtService.getRefreshExpirationInstant())
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                refreshTokenValue,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                UserProfileResponse.from(user)
        );
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
