package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.admin.SystemConfigResponse.DroneConfigDto;
import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.SystemConfig;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.ConfigChangeHistoryRepository;
import com.iscapstone.backend.repository.DroneRepository;
import com.iscapstone.backend.repository.RefreshTokenRepository;
import com.iscapstone.backend.repository.SystemConfigRepository;
import com.iscapstone.backend.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private SystemConfigRepository configRepository;
    @Mock
    private ConfigChangeHistoryRepository historyRepository;
    @Mock
    private DroneRepository droneRepository;

    private AdminUserService adminUserService;
    private AdminConfigService adminConfigService;

    @BeforeEach
    void setUp() {
        adminUserService = new AdminUserService(userRepository, refreshTokenRepository, new BCryptPasswordEncoder());
        adminConfigService = new AdminConfigService(configRepository, historyRepository, userRepository, droneRepository);
    }

    @Test
    void adminCannotLockSelf() {
        UUID adminId = UUID.randomUUID();
        assertThatThrownBy(() -> adminUserService.updateStatus(adminId, AccountStatus.LOCKED, adminId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void lockingUserRevokesRefreshTokens() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        User target = User.builder()
                .id(targetId)
                .email("user@dronedss.local")
                .passwordHash("hash")
                .fullName("User")
                .role(Role.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();

        when(userRepository.findById(targetId)).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = adminUserService.updateStatus(targetId, AccountStatus.LOCKED, adminId);

        assertThat(res.status()).isEqualTo(AccountStatus.LOCKED);
        verify(refreshTokenRepository).revokeAllByUser(target);
    }

    @Test
    void updatingDroneConfigRecordsChangeHistory() {
        SystemConfig existing = SystemConfig.builder()
                .id(1L)
                .droneMaxPayloadKg(5.0)
                .droneFlightSpeedMs(14.0)
                .droneBatteryCapacityWh(650.0)
                .weatherCondition("CLEAR")
                .depotName("Depot")
                .depotAddress("Hanoi")
                .build();

        when(configRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(configRepository.save(any(SystemConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        var updated = adminConfigService.updateDroneConfig(
                new DroneConfigDto(6.0, 14.0, 700.0),
                "admin@dronedss.local"
        );

        assertThat(updated.drone().maxPayloadKg()).isEqualTo(6.0);
        assertThat(updated.drone().batteryCapacityWh()).isEqualTo(700.0);
        verify(historyRepository).saveAll(anyList());
    }
}
