package com.chargequeue.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehicles", indexes = {
        @Index(name = "idx_vehicles_user", columnList = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "registration_number", nullable = false, unique = true, length = 30)
    private String registrationNumber;

    @Column(nullable = false, length = 80)
    private String manufacturer;

    @Column(nullable = false, length = 80)
    private String model;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_category", nullable = false, length = 30)
    private VehicleCategory vehicleCategory;

    @Column(name = "battery_capacity_kwh", nullable = false, precision = 6, scale = 2)
    private BigDecimal batteryCapacityKwh;

    @Column(name = "current_battery_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal currentBatteryPct;

    @Column(name = "desired_battery_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal desiredBatteryPct;

    @Enumerated(EnumType.STRING)
    @Column(name = "supported_connector_type", nullable = false, length = 30)
    private ConnectorType supportedConnectorType;

    @Column(name = "max_ac_power_kw", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxAcPowerKw;

    @Column(name = "max_dc_power_kw", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxDcPowerKw;

    @Column(name = "efficiency_kwh_per_100km", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal efficiencyKwhPer100Km = new BigDecimal("15.00");

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
