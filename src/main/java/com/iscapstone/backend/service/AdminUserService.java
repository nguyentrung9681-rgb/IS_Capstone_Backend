package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.admin.CreateUserRequest;
import com.iscapstone.backend.dto.admin.UpdateUserRequest;
import com.iscapstone.backend.dto.profile.UserProfileResponse;
import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.RefreshTokenRepository;
import com.iscapstone.backend.repository.UserRepository;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final String DEFAULT_CREATED_PASSWORD = "Password@123";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserProfileResponse> listUsers(String search, Role role, AccountStatus status) {
        String q = search == null ? "" : search.trim().toLowerCase();
        return userRepository.findAll().stream()
                .filter(u -> q.isEmpty()
                        || u.getFullName().toLowerCase().contains(q)
                        || u.getEmail().toLowerCase().contains(q))
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> status == null || u.getStatus() == status)
                .sorted(Comparator.comparing(User::getCreatedAt).reversed())
                .map(UserProfileResponse::from)
                .toList();
    }

    @Transactional
    public UserProfileResponse createUser(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS",
                    "An account with this email already exists");
        }

        String rawPassword = (request.password() != null && !request.password().isBlank())
                ? request.password()
                : DEFAULT_CREATED_PASSWORD;

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .fullName(request.fullName().trim())
                .phone(trimToNull(request.phone()))
                .address(trimToNull(request.address()))
                .role(request.role())
                .status(AccountStatus.ACTIVE)
                .build();

        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserProfileResponse updateUser(UUID userId, UpdateUserRequest request) {
        User user = findUserOrThrow(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(trimToNull(request.phone()));
        user.setAddress(trimToNull(request.address()));
        user.setRole(request.role());
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserProfileResponse updateStatus(UUID userId, AccountStatus status, UUID actingAdminId) {
        if (userId.equals(actingAdminId) && status == AccountStatus.LOCKED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_LOCK_SELF",
                    "You cannot lock your own administrator account");
        }
        User user = findUserOrThrow(userId);
        user.setStatus(status);
        User saved = userRepository.save(user);
        if (status == AccountStatus.LOCKED) {
            refreshTokenRepository.revokeAllByUser(saved);
        }
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public UserProfileResponse updateRole(UUID userId, Role role, UUID actingAdminId) {
        if (userId.equals(actingAdminId) && role != Role.ADMIN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_DEMOTE_SELF",
                    "You cannot remove your own ADMIN role");
        }
        User user = findUserOrThrow(userId);
        user.setRole(role);
        return UserProfileResponse.from(userRepository.save(user));
    }

    private User findUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
