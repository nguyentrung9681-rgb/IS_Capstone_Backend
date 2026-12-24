package com.iscapstone.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "delivery_plans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "plan_code", nullable = false, unique = true, length = 40)
    private String planCode;

    @Column(name = "scenario_name", nullable = false, length = 150)
    private String scenarioName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AlgorithmType algorithm;

    @Column(name = "weather_condition", nullable = false, length = 30)
    private String weatherCondition;

    @Column(name = "depot_name", nullable = false, length = 150)
    private String depotName;

    @Column(name = "depot_coord_x", nullable = false)
    private double depotCoordX;

    @Column(name = "depot_coord_y", nullable = false)
    private double depotCoordY;

    @Column(name = "served_orders", nullable = false)
    private int servedOrders;

    @Column(name = "total_orders", nullable = false)
    private int totalOrders;

    @Column(name = "completion_time_min", nullable = false)
    private int completionTimeMin;

    @Column(name = "on_time_rate", nullable = false)
    private int onTimeRate;

    @Column(name = "total_energy_wh", nullable = false)
    private double totalEnergyWh;

    @Column(name = "dss_score", nullable = false)
    private double dssScore;

    @Column(name = "payload_ok", nullable = false)
    private boolean payloadOk;

    @Column(name = "battery_ok", nullable = false)
    private boolean batteryOk;

    @Column(name = "reserve_ok", nullable = false)
    private boolean reserveOk;

    @Column(name = "time_window_ok", nullable = false)
    private boolean timeWindowOk;

    @Column(name = "routes_json", nullable = false, columnDefinition = "TEXT")
    private String routesJson;

    @Column(nullable = false)
    @Builder.Default
    private boolean selected = false;

    @Column(name = "created_by", nullable = false, length = 150)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }
}
