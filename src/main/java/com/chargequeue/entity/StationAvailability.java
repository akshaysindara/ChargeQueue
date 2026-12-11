package com.chargequeue.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "station_availability")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StationAvailability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false, unique = true)
    private ChargingStation station;

    @Column(name = "total_chargers", nullable = false)
    @Builder.Default
    private Integer totalChargers = 0;

    @Column(name = "available_chargers", nullable = false)
    @Builder.Default
    private Integer availableChargers = 0;

    @Column(name = "occupied_chargers", nullable = false)
    @Builder.Default
    private Integer occupiedChargers = 0;

    @Column(name = "reserved_chargers", nullable = false)
    @Builder.Default
    private Integer reservedChargers = 0;

    @Column(name = "out_of_service_chargers", nullable = false)
    @Builder.Default
    private Integer outOfServiceChargers = 0;

    @Column(name = "active_queue_count", nullable = false)
    @Builder.Default
    private Integer activeQueueCount = 0;

    @Column(name = "estimated_wait_minutes", nullable = false)
    @Builder.Default
    private Integer estimatedWaitMinutes = 0;

    @Column(name = "last_updated_at", nullable = false)
    private LocalDateTime lastUpdatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.lastUpdatedAt = LocalDateTime.now();
    }
}
