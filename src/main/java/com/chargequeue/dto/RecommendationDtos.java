package com.chargequeue.dto;

import com.chargequeue.entity.ConnectorType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

public final class RecommendationDtos {
    private RecommendationDtos() {}

    @Data
    public static class RecommendationRequest {
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        private Double latitude;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        private Double longitude;
        @Min(1) @Max(250)
        private Double radiusKm = 25.0;
        private Long vehicleId;
        private ConnectorType connectorType;
        @DecimalMin("0.0") @DecimalMax("100.0")
        private Double currentBatteryPct;
        @DecimalMin("0.0") @DecimalMax("100.0")
        private Double desiredBatteryPct;
        private Double batteryCapacityKwh;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ScoreBreakdown {
        private double distanceScore;
        private double availabilityScore;
        private double compatibilityScore;
        private double chargingSpeedScore;
        private double waitingTimeScore;
        private double costScore;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StationRecommendationResponse {
        private StationDtos.StationResponse station;
        private double recommendationScore;
        private int rank;
        private Integer estimatedChargingMinutes;
        private BigDecimal estimatedEnergyKwh;
        private BigDecimal estimatedCost;
        private ScoreBreakdown scoreBreakdown;
        private String explanation;
    }

    @Data
    public static class ChargingTimeRequest {
        @NotNull @DecimalMin("1.0")
        private Double batteryCapacityKwh;
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0")
        private Double currentBatteryPct;
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0")
        private Double targetBatteryPct;
        @NotNull @DecimalMin("1.0")
        private Double chargerPowerKw;
        private Double chargingEfficiency;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChargingTimeResponse {
        private double energyRequiredKwh;
        private double effectivePowerKw;
        private double estimatedHours;
        private int estimatedMinutes;
        private String formattedDuration;
        private String disclaimer;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecommendationResult {
        private List<StationRecommendationResponse> recommendations;
        private int totalEvaluated;
        private int totalFilteredOut;
        private String summaryNote;
    }
}
