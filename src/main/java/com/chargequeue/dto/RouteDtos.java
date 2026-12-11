package com.chargequeue.dto;

import com.chargequeue.entity.ConnectorType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

public final class RouteDtos {
    private RouteDtos() {}

    @Data
    public static class RouteRequest {
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        private Double originLat;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        private Double originLng;
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        private Double destinationLat;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        private Double destinationLng;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RouteResponse {
        private double distanceKm;
        private int durationMinutes;
        private List<double[]> polylineCoordinates; // [lat, lng]
        private boolean fallbackUsed;
        private String warning;
    }

    @Data
    public static class RouteChargingStopsRequest {
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        private Double originLat;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        private Double originLng;
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        private Double destinationLat;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        private Double destinationLng;
        private Long vehicleId;
        private ConnectorType connectorType;
        @DecimalMin("1.0")
        private Double batteryCapacityKwh = 40.0;
        @DecimalMin("0.0") @DecimalMax("100.0")
        private Double currentBatteryPct = 40.0;
        @DecimalMin("0.0") @DecimalMax("100.0")
        private Double desiredBatteryPct = 80.0;
        @DecimalMin("5.0") @DecimalMax("60.0")
        private Double consumptionKwhPer100Km = 15.0;
        @DecimalMin("5.0") @DecimalMax("40.0")
        private Double safetyReservePct = 15.0;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RouteChargingStopsResponse {
        private RouteResponse route;
        private double availableEnergyKwh;
        private double usableEnergyAfterReserveKwh;
        private double estimatedRangeKm;
        private boolean chargingStopRequired;
        private String energyWarning;
        private List<RecommendationDtos.StationRecommendationResponse> recommendedStops;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LocationSuggestion {
        private String displayName;
        private String city;
        private String state;
        private double latitude;
        private double longitude;
        private String source; // NOMINATIM or LOCAL_TN
    }
}
