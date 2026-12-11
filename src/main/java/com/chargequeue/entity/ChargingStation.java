package com.chargequeue.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "charging_stations", indexes = {
        @Index(name = "idx_stations_city", columnList = "city"),
        @Index(name = "idx_stations_state", columnList = "state"),
        @Index(name = "idx_stations_coords", columnList = "latitude, longitude"),
        @Index(name = "idx_stations_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChargingStation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "operator_name", nullable = false, length = 120)
    private String operatorName;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 80)
    private String district;

    @Column(nullable = false, length = 80)
    @Builder.Default
    private String state = "Tamil Nadu";

    @Column(name = "postal_code", nullable = false, length = 15)
    private String postalCode;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "contact_info", length = 100)
    private String contactInfo;

    @Column(name = "operating_hours", nullable = false, length = 80)
    @Builder.Default
    private String operatingHours = "24x7";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private StationStatus status = StationStatus.OPEN;

    @Column(length = 255)
    private String facilities;

    @Column(name = "base_price_per_kwh", nullable = false, precision = 7, scale = 2)
    private BigDecimal basePricePerKwh;

    @Column(name = "is_sample_data", nullable = false)
    @Builder.Default
    private Boolean isSampleData = true;

    @OneToMany(mappedBy = "station", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Charger> chargers = new ArrayList<>();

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
