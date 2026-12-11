package com.chargequeue.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "chargers",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_station_charger_code", columnNames = {"station_id", "charger_code"})
        },
        indexes = {
                @Index(name = "idx_chargers_station_status", columnList = "station_id, status"),
                @Index(name = "idx_chargers_connector", columnList = "connector_type")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Charger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private ChargingStation station;

    @Column(name = "charger_code", nullable = false, length = 40)
    private String chargerCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "connector_type", nullable = false, length = 30)
    private ConnectorType connectorType;

    @Enumerated(EnumType.STRING)
    @Column(name = "charger_type", nullable = false, length = 10)
    private ChargerType chargerType;

    @Column(name = "power_rating_kw", nullable = false, precision = 6, scale = 2)
    private BigDecimal powerRatingKw;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ChargerStatus status = ChargerStatus.AVAILABLE;

    @Column(name = "price_per_kwh", nullable = false, precision = 7, scale = 2)
    private BigDecimal pricePerKwh;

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
