package com.iscapstone.backend.dto.admin;

import com.iscapstone.backend.entity.SystemConfig;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record SystemConfigResponse(
        DroneConfigDto drone,
        EnergyConfigDto energy,
        BatteryConfigDto battery,
        WeatherConfigDto weather,
        WeightsConfigDto weights,
        RulesConfigDto rules,
        DepotConfigDto depot,
        Instant updatedAt
) {
    public static SystemConfigResponse from(SystemConfig c) {
        return new SystemConfigResponse(
                new DroneConfigDto(c.getDroneMaxPayloadKg(), c.getDroneFlightSpeedMs(), c.getDroneBatteryCapacityWh()),
                new EnergyConfigDto(c.getEnergyBasePowerW(), c.getEnergyPayloadFactorWPerKg(), c.getEnergyHeadwindFactor(), c.getEnergyHoverPowerW()),
                new BatteryConfigDto(c.getBatteryMinReservePercent(), c.getBatteryCriticalThresholdPercent(), c.getBatteryRechargeTimeMin()),
                new WeatherConfigDto(c.getWeatherCondition(), c.getWeatherWindSpeedMs(), c.getWeatherTemperatureC(), c.getWeatherRainPenaltyPercent()),
                new WeightsConfigDto(c.getWeightEnergy(), c.getWeightOnTime(), c.getWeightCompletionTime()),
                new RulesConfigDto(c.getRuleMaxOrderWeightKg(), c.getRuleMaxPackageLengthCm(), c.getRuleDefaultTimeWindowMin(), c.isRuleAllowSplitDelivery()),
                new DepotConfigDto(c.getDepotName(), c.getDepotAddress(), c.getDepotCoordX(), c.getDepotCoordY()),
                c.getUpdatedAt()
        );
    }

    public record DroneConfigDto(
            @DecimalMin("0.5") double maxPayloadKg,
            @DecimalMin("1.0") double flightSpeedMs,
            @DecimalMin("50.0") double batteryCapacityWh
    ) {}

    public record EnergyConfigDto(
            @DecimalMin("10.0") double basePowerW,
            @DecimalMin("0.0") double payloadFactorWPerKg,
            @DecimalMin("0.5") double headwindFactor,
            @DecimalMin("10.0") double hoverPowerW
    ) {}

    public record BatteryConfigDto(
            @Min(5) @Max(50) int minReservePercent,
            @Min(1) @Max(30) int criticalThresholdPercent,
            @Min(5) int rechargeTimeMin
    ) {}

    public record WeatherConfigDto(
            @NotBlank String condition,
            @DecimalMin("0.0") double windSpeedMs,
            double temperatureC,
            @Min(0) @Max(80) int rainPenaltyPercent
    ) {}

    public record WeightsConfigDto(
            @DecimalMin("0.0") @DecimalMax("1.0") double energyWeight,
            @DecimalMin("0.0") @DecimalMax("1.0") double onTimeWeight,
            @DecimalMin("0.0") @DecimalMax("1.0") double completionTimeWeight
    ) {}

    public record RulesConfigDto(
            @DecimalMin("0.1") double maxOrderWeightKg,
            @Min(5) int maxPackageLengthCm,
            @Min(10) int defaultTimeWindowMin,
            boolean allowSplitDelivery
    ) {}

    public record DepotConfigDto(
            @NotBlank String name,
            @NotBlank String address,
            @DecimalMin("0.0") @DecimalMax("100.0") double coordX,
            @DecimalMin("0.0") @DecimalMax("100.0") double coordY
    ) {}
}
