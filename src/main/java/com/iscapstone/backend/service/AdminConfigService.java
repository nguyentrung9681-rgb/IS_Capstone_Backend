package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.admin.AdminDashboardResponse;
import com.iscapstone.backend.dto.admin.ConfigChangeHistoryResponse;
import com.iscapstone.backend.dto.admin.SystemConfigResponse;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.BatteryConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.DepotConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.DroneConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.EnergyConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.RulesConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.WeatherConfigDto;
import com.iscapstone.backend.dto.admin.SystemConfigResponse.WeightsConfigDto;
import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.ConfigChangeHistory;
import com.iscapstone.backend.entity.DroneStatus;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.SystemConfig;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.repository.ConfigChangeHistoryRepository;
import com.iscapstone.backend.repository.DroneRepository;
import com.iscapstone.backend.repository.SystemConfigRepository;
import com.iscapstone.backend.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminConfigService {

    public static final long DEFAULT_CONFIG_ID = 1L;

    private final SystemConfigRepository configRepository;
    private final ConfigChangeHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final DroneRepository droneRepository;

    @Transactional
    public SystemConfig getOrCreateConfigEntity() {
        return configRepository.findById(DEFAULT_CONFIG_ID).orElseGet(() -> {
            SystemConfig defaults = SystemConfig.builder()
                    .id(DEFAULT_CONFIG_ID)
                    .droneMaxPayloadKg(5.0)
                    .droneFlightSpeedMs(14.0)
                    .droneBatteryCapacityWh(650.0)
                    .energyBasePowerW(180.0)
                    .energyPayloadFactorWPerKg(28.0)
                    .energyHeadwindFactor(1.12)
                    .energyHoverPowerW(210.0)
                    .batteryMinReservePercent(20)
                    .batteryCriticalThresholdPercent(10)
                    .batteryRechargeTimeMin(35)
                    .weatherCondition("CLEAR")
                    .weatherWindSpeedMs(4.5)
                    .weatherTemperatureC(27.0)
                    .weatherRainPenaltyPercent(0)
                    .weightEnergy(0.4)
                    .weightOnTime(0.4)
                    .weightCompletionTime(0.2)
                    .ruleMaxOrderWeightKg(4.5)
                    .ruleMaxPackageLengthCm(45)
                    .ruleDefaultTimeWindowMin(60)
                    .ruleAllowSplitDelivery(false)
                    .depotName("Depot Trung tâm Hòa Lạc")
                    .depotAddress("Khu CNC Hòa Lạc, Thạch Thất, Hà Nội")
                    .depotCoordX(50.0)
                    .depotCoordY(50.0)
                    .build();
            return configRepository.save(defaults);
        });
    }

    @Transactional
    public SystemConfigResponse getConfig() {
        return SystemConfigResponse.from(getOrCreateConfigEntity());
    }

    @Transactional
    public SystemConfigResponse updateDroneConfig(DroneConfigDto dto, String adminEmail) {
        SystemConfig c = getOrCreateConfigEntity();
        List<ConfigChangeHistory> logs = new ArrayList<>();
        recordIfChanged(logs, "Thông số Drone", "maxPayloadKg", c.getDroneMaxPayloadKg(), dto.maxPayloadKg(), adminEmail);
        recordIfChanged(logs, "Thông số Drone", "flightSpeedMs", c.getDroneFlightSpeedMs(), dto.flightSpeedMs(), adminEmail);
        recordIfChanged(logs, "Thông số Drone", "batteryCapacityWh", c.getDroneBatteryCapacityWh(), dto.batteryCapacityWh(), adminEmail);

        c.setDroneMaxPayloadKg(dto.maxPayloadKg());
        c.setDroneFlightSpeedMs(dto.flightSpeedMs());
        c.setDroneBatteryCapacityWh(dto.batteryCapacityWh());
        return saveConfigAndLogs(c, logs);
    }

    @Transactional
    public SystemConfigResponse updateEnergyConfig(EnergyConfigDto dto, String adminEmail) {
        SystemConfig c = getOrCreateConfigEntity();
        List<ConfigChangeHistory> logs = new ArrayList<>();
        recordIfChanged(logs, "Mô hình năng lượng", "basePowerW", c.getEnergyBasePowerW(), dto.basePowerW(), adminEmail);
        recordIfChanged(logs, "Mô hình năng lượng", "payloadFactorWPerKg", c.getEnergyPayloadFactorWPerKg(), dto.payloadFactorWPerKg(), adminEmail);
        recordIfChanged(logs, "Mô hình năng lượng", "headwindFactor", c.getEnergyHeadwindFactor(), dto.headwindFactor(), adminEmail);
        recordIfChanged(logs, "Mô hình năng lượng", "hoverPowerW", c.getEnergyHoverPowerW(), dto.hoverPowerW(), adminEmail);

        c.setEnergyBasePowerW(dto.basePowerW());
        c.setEnergyPayloadFactorWPerKg(dto.payloadFactorWPerKg());
        c.setEnergyHeadwindFactor(dto.headwindFactor());
        c.setEnergyHoverPowerW(dto.hoverPowerW());
        return saveConfigAndLogs(c, logs);
    }

    @Transactional
    public SystemConfigResponse updateBatteryConfig(BatteryConfigDto dto, String adminEmail) {
        SystemConfig c = getOrCreateConfigEntity();
        List<ConfigChangeHistory> logs = new ArrayList<>();
        recordIfChanged(logs, "Pin & Dự trữ", "minReservePercent", c.getBatteryMinReservePercent(), dto.minReservePercent(), adminEmail);
        recordIfChanged(logs, "Pin & Dự trữ", "criticalThresholdPercent", c.getBatteryCriticalThresholdPercent(), dto.criticalThresholdPercent(), adminEmail);
        recordIfChanged(logs, "Pin & Dự trữ", "rechargeTimeMin", c.getBatteryRechargeTimeMin(), dto.rechargeTimeMin(), adminEmail);

        c.setBatteryMinReservePercent(dto.minReservePercent());
        c.setBatteryCriticalThresholdPercent(dto.criticalThresholdPercent());
        c.setBatteryRechargeTimeMin(dto.rechargeTimeMin());
        return saveConfigAndLogs(c, logs);
    }

    @Transactional
    public SystemConfigResponse updateWeatherConfig(WeatherConfigDto dto, String adminEmail) {
        SystemConfig c = getOrCreateConfigEntity();
        List<ConfigChangeHistory> logs = new ArrayList<>();
        recordIfChanged(logs, "Điều kiện thời tiết", "condition", c.getWeatherCondition(), dto.condition().trim(), adminEmail);
        recordIfChanged(logs, "Điều kiện thời tiết", "windSpeedMs", c.getWeatherWindSpeedMs(), dto.windSpeedMs(), adminEmail);
        recordIfChanged(logs, "Điều kiện thời tiết", "temperatureC", c.getWeatherTemperatureC(), dto.temperatureC(), adminEmail);
        recordIfChanged(logs, "Điều kiện thời tiết", "rainPenaltyPercent", c.getWeatherRainPenaltyPercent(), dto.rainPenaltyPercent(), adminEmail);

        c.setWeatherCondition(dto.condition().trim());
        c.setWeatherWindSpeedMs(dto.windSpeedMs());
        c.setWeatherTemperatureC(dto.temperatureC());
        c.setWeatherRainPenaltyPercent(dto.rainPenaltyPercent());
        return saveConfigAndLogs(c, logs);
    }

    @Transactional
    public SystemConfigResponse updateWeightsConfig(WeightsConfigDto dto, String adminEmail) {
        SystemConfig c = getOrCreateConfigEntity();
        List<ConfigChangeHistory> logs = new ArrayList<>();
        recordIfChanged(logs, "Trọng số quyết định", "energyWeight", c.getWeightEnergy(), dto.energyWeight(), adminEmail);
        recordIfChanged(logs, "Trọng số quyết định", "onTimeWeight", c.getWeightOnTime(), dto.onTimeWeight(), adminEmail);
        recordIfChanged(logs, "Trọng số quyết định", "completionTimeWeight", c.getWeightCompletionTime(), dto.completionTimeWeight(), adminEmail);

        c.setWeightEnergy(dto.energyWeight());
        c.setWeightOnTime(dto.onTimeWeight());
        c.setWeightCompletionTime(dto.completionTimeWeight());
        return saveConfigAndLogs(c, logs);
    }

    @Transactional
    public SystemConfigResponse updateRulesConfig(RulesConfigDto dto, String adminEmail) {
        SystemConfig c = getOrCreateConfigEntity();
        List<ConfigChangeHistory> logs = new ArrayList<>();
        recordIfChanged(logs, "Quy tắc giao hàng", "maxOrderWeightKg", c.getRuleMaxOrderWeightKg(), dto.maxOrderWeightKg(), adminEmail);
        recordIfChanged(logs, "Quy tắc giao hàng", "maxPackageLengthCm", c.getRuleMaxPackageLengthCm(), dto.maxPackageLengthCm(), adminEmail);
        recordIfChanged(logs, "Quy tắc giao hàng", "defaultTimeWindowMin", c.getRuleDefaultTimeWindowMin(), dto.defaultTimeWindowMin(), adminEmail);
        recordIfChanged(logs, "Quy tắc giao hàng", "allowSplitDelivery", c.isRuleAllowSplitDelivery(), dto.allowSplitDelivery(), adminEmail);

        c.setRuleMaxOrderWeightKg(dto.maxOrderWeightKg());
        c.setRuleMaxPackageLengthCm(dto.maxPackageLengthCm());
        c.setRuleDefaultTimeWindowMin(dto.defaultTimeWindowMin());
        c.setRuleAllowSplitDelivery(dto.allowSplitDelivery());
        return saveConfigAndLogs(c, logs);
    }

    @Transactional
    public SystemConfigResponse updateDepotConfig(DepotConfigDto dto, String adminEmail) {
        SystemConfig c = getOrCreateConfigEntity();
        List<ConfigChangeHistory> logs = new ArrayList<>();
        recordIfChanged(logs, "Depot mặc định", "name", c.getDepotName(), dto.name().trim(), adminEmail);
        recordIfChanged(logs, "Depot mặc định", "address", c.getDepotAddress(), dto.address().trim(), adminEmail);
        recordIfChanged(logs, "Depot mặc định", "coordX", c.getDepotCoordX(), dto.coordX(), adminEmail);
        recordIfChanged(logs, "Depot mặc định", "coordY", c.getDepotCoordY(), dto.coordY(), adminEmail);

        c.setDepotName(dto.name().trim());
        c.setDepotAddress(dto.address().trim());
        c.setDepotCoordX(dto.coordX());
        c.setDepotCoordY(dto.coordY());
        return saveConfigAndLogs(c, logs);
    }

    @Transactional(readOnly = true)
    public List<ConfigChangeHistoryResponse> getConfigHistory() {
        return historyRepository.findAllByOrderByChangedAtDesc().stream()
                .map(ConfigChangeHistoryResponse::from)
                .toList();
    }

    @Transactional
    public AdminDashboardResponse getDashboard() {
        List<User> allUsers = userRepository.findAll();
        long activeUsers = allUsers.stream().filter(u -> u.getStatus() == AccountStatus.ACTIVE).count();
        long lockedUsers = allUsers.stream().filter(u -> u.getStatus() == AccountStatus.LOCKED).count();
        long adminCount = allUsers.stream().filter(u -> u.getRole() == Role.ADMIN).count();
        long managerCount = allUsers.stream().filter(u -> u.getRole() == Role.MANAGER).count();
        long customerCount = allUsers.stream().filter(u -> u.getRole() == Role.CUSTOMER).count();

        long totalDrones = droneRepository.count();
        long availableDrones = droneRepository.countByStatus(DroneStatus.AVAILABLE);

        SystemConfigResponse config = getConfig();
        List<ConfigChangeHistoryResponse> recent = historyRepository.findTop10ByOrderByChangedAtDesc().stream()
                .map(ConfigChangeHistoryResponse::from)
                .toList();

        return new AdminDashboardResponse(
                allUsers.size(),
                activeUsers,
                lockedUsers,
                adminCount,
                managerCount,
                customerCount,
                totalDrones,
                availableDrones,
                config,
                recent
        );
    }

    private SystemConfigResponse saveConfigAndLogs(SystemConfig config, List<ConfigChangeHistory> logs) {
        SystemConfig saved = configRepository.save(config);
        if (!logs.isEmpty()) {
            historyRepository.saveAll(logs);
        }
        return SystemConfigResponse.from(saved);
    }

    private void recordIfChanged(
            List<ConfigChangeHistory> logs,
            String section,
            String key,
            Object oldVal,
            Object newVal,
            String changedBy) {
        String oldStr = String.valueOf(oldVal);
        String newStr = String.valueOf(newVal);
        if (!Objects.equals(oldStr, newStr)) {
            logs.add(ConfigChangeHistory.builder()
                    .section(section)
                    .configKey(key)
                    .oldValue(oldStr)
                    .newValue(newStr)
                    .changedBy(changedBy)
                    .build());
        }
    }
}
