package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.auth.AuthResponse;
import com.iscapstone.backend.dto.auth.LoginRequest;
import com.iscapstone.backend.dto.auth.RefreshTokenRequest;
import com.iscapstone.backend.dto.auth.RegisterRequest;
import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.RefreshToken;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.RefreshTokenRepository;
import com.iscapstone.backend.repository.UserRepository;
import com.iscapstone.backend.security.JwtService;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970",
                900_000L,
                604_800_000L
        );
        authService = new AuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService);
    }

    @Test
    void loginSuccessReturnsAccessAndRefreshTokens() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("manager@dronedss.local")
                .passwordHash(passwordEncoder.encode("Manager@123"))
                .fullName("Operations Manager")
                .role(Role.MANAGER)
                .status(AccountStatus.ACTIVE)
                .build();

        when(userRepository.findByEmailIgnoreCase("manager@dronedss.local")).thenReturn(Optional.of(user));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.login(new LoginRequest("manager@dronedss.local", "Manager@123"));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().role()).isEqualTo(Role.MANAGER);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void loginRejectsLockedAccount() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("locked@dronedss.local")
                .passwordHash(passwordEncoder.encode("Secret@123"))
                .fullName("Locked User")
                .role(Role.CUSTOMER)
                .status(AccountStatus.LOCKED)
                .build();

        when(userRepository.findByEmailIgnoreCase("locked@dronedss.local")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("locked@dronedss.local", "Secret@123")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void registerCustomerCreatesCustomerAndReturnsTokens() {
        when(userRepository.existsByEmailIgnoreCase("new@dronedss.local")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.registerCustomer(new RegisterRequest(
                "new@dronedss.local",
                "Pass@123",
                "New Customer",
                "0901234567",
                "Hanoi"
        ));

        assertThat(response.user().role()).isEqualTo(Role.CUSTOMER);
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
    }

    @Test
    void refreshRotatesTokenAndRevokesOldOne() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("customer@dronedss.local")
                .passwordHash("hash")
                .fullName("Customer")
                .role(Role.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();

        String oldTokenValue = jwtService.generateRefreshToken(user);
        RefreshToken stored = RefreshToken.builder()
                .id(UUID.randomUUID())
                .token(oldTokenValue)
                .user(user)
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken(oldTokenValue)).thenReturn(Optional.of(stored));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.refresh(new RefreshTokenRequest(oldTokenValue));

        assertThat(stored.isRevoked()).isTrue();
        assertThat(response.refreshToken()).isNotEqualTo(oldTokenValue);
        assertThat(response.accessToken()).isNotBlank();
    }
}
