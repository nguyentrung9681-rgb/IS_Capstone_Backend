package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.admin.CreateUserRequest;
import com.iscapstone.backend.dto.admin.UpdateUserRequest;
import com.iscapstone.backend.dto.admin.UpdateUserRoleRequest;
import com.iscapstone.backend.dto.admin.UpdateUserStatusRequest;
import com.iscapstone.backend.dto.profile.UserProfileResponse;
import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.security.CustomUserDetails;
import com.iscapstone.backend.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Tag(name = "Admin User Management", description = "Create, view, edit, lock/activate, and assign roles")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    @Operation(summary = "List users with optional search, role, and status filters")
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) AccountStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.listUsers(search, role, status)));
    }

    @PostMapping
    @Operation(summary = "Create a new user account")
    public ResponseEntity<ApiResponse<UserProfileResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User created", adminUserService.createUser(request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edit user profile and role")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User updated", adminUserService.updateUser(id, request)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Lock or activate a user account")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated",
                adminUserService.updateStatus(id, request.status(), currentUser.getId())));
    }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Change a user's role")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRoleRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("User role updated",
                adminUserService.updateRole(id, request.role(), currentUser.getId())));
    }
}
