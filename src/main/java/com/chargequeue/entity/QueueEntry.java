package com.chargequeue.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "queue_entries", indexes = {
        @Index(name = "idx_queue_station_status", columnList = "station_id, status, priority_score")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QueueEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private ChargingStation station;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_connector_type", nullable = false, length = 30)
    private ConnectorType preferredConnectorType;

    @Column(name = "battery_urgency_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal batteryUrgencyPct;

    @Column(name = "desired_battery_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal desiredBatteryPct;

    @Column(name = "required_energy_kwh", nullable = false, precision = 7, scale = 2)
    private BigDecimal requiredEnergyKwh;

    @Column(name = "priority_score", nullable = false)
    @Builder.Default
    private Double priorityScore = 0.0;

    @Column(name = "queue_position", nullable = false)
    @Builder.Default
    private Integer queuePosition = 0;

    @Column(name = "estimated_wait_minutes", nullable = false)
    @Builder.Default
    private Integer estimatedWaitMinutes = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private QueueStatus status = QueueStatus.WAITING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "allocated_charger_id")
    private Charger allocatedCharger;

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;

    @Column(name = "allocated_at")
    private LocalDateTime allocatedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (this.joinedAt == null) {
            this.joinedAt = LocalDateTime.now();
        }
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
