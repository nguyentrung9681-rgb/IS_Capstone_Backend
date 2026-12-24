package com.iscapstone.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "system_configs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemConfig {

    @Id
    private Long id;

    // Drone defaults
    @Column(name = "drone_max_payload_kg", nullable = false)
    private double droneMaxPayloadKg;

    @Column(name = "drone_flight_speed_ms", nullable = false)
    private double droneFlightSpeedMs;

    @Column(name = "drone_battery_capacity_wh", nullable = false)
    private double droneBatteryCapacityWh;

    // Energy model
    @Column(name = "energy_base_power_w", nullable = false)
    private double energyBasePowerW;

    @Column(name = "energy_payload_factor_w_per_kg", nullable = false)
    private double energyPayloadFactorWPerKg;

    @Column(name = "energy_headwind_factor", nullable = false)
    private double energyHeadwindFactor;

    @Column(name = "energy_hover_power_w", nullable = false)
    private double energyHoverPowerW;

    // Battery constraints
    @Column(name = "battery_min_reserve_percent", nullable = false)
    private int batteryMinReservePercent;

    @Column(name = "battery_critical_threshold_percent", nullable = false)
    private int batteryCriticalThresholdPercent;

    @Column(name = "battery_recharge_time_min", nullable = false)
    private int batteryRechargeTimeMin;

    // Weather
    @Column(name = "weather_condition", nullable = false, length = 30)
    private String weatherCondition;

    @Column(name = "weather_wind_speed_ms", nullable = false)
    private double weatherWindSpeedMs;

    @Column(name = "weather_temperature_c", nullable = false)
    private double weatherTemperatureC;

    @Column(name = "weather_rain_penalty_percent", nullable = false)
    private int weatherRainPenaltyPercent;

    // Decision weights
    @Column(name = "weight_energy", nullable = false)
    private double weightEnergy;

    @Column(name = "weight_on_time", nullable = false)
    private double weightOnTime;

    @Column(name = "weight_completion_time", nullable = false)
    private double weightCompletionTime;

    // Delivery rules
    @Column(name = "rule_max_order_weight_kg", nullable = false)
    private double ruleMaxOrderWeightKg;

    @Column(name = "rule_max_package_length_cm", nullable = false)
    private int ruleMaxPackageLengthCm;

    @Column(name = "rule_default_time_window_min", nullable = false)
    private int ruleDefaultTimeWindowMin;

    @Column(name = "rule_allow_split_delivery", nullable = false)
    private boolean ruleAllowSplitDelivery;

    // Default Depot
    @Column(name = "depot_name", nullable = false, length = 150)
    private String depotName;

    @Column(name = "depot_address", nullable = false, length = 255)
    private String depotAddress;

    @Column(name = "depot_coord_x", nullable = false)
    private double depotCoordX;

    @Column(name = "depot_coord_y", nullable = false)
    private double depotCoordY;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void onTouch() {
        this.updatedAt = Instant.now();
    }
}
