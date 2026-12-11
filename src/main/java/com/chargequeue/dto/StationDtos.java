package com.chargequeue.dto;

import com.chargequeue.entity.ChargerStatus;
import com.chargequeue.entity.ChargerType;
import com.chargequeue.entity.ConnectorType;
import com.chargequeue.entity.StationStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class StationDtos {
    private StationDtos() {}

    @Data
    public static class StationRequest {
        @NotBlank
        private String name;
        @NotBlank
        private String operatorName;
        @NotBlank
        private String address;
        @NotBlank
        private String city;
        @NotBlank
        private String district;
        private String state = "Tamil Nadu";
        @NotBlank
        private String postalCode;
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        private Double latitude;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        private Double longitude;
        private String contactInfo;
        private String operatingHours = "24x7";
        private StationStatus status = StationStatus.OPEN;
        private String facilities;
        @NotNull @DecimalMin("1.0")
        private BigDecimal basePricePerKwh;
        private Boolean isSampleData = true;
    }

    @Data
    public static class ChargerRequest {
        @NotBlank
        private String chargerCode;
        @NotNull
        private ConnectorType connectorType;
        @NotNull
        private ChargerType chargerType;
        @NotNull @DecimalMin("1.0")
        private BigDecimal powerRatingKw;
        private ChargerStatus status = ChargerStatus.AVAILABLE;
        @NotNull @DecimalMin("1.0")
        private BigDecimal pricePerKwh;
    }

    @Data
    public static class ChargerStatusUpdateRequest {
        @NotNull
        private ChargerStatus status;
    }

    @Data
    public static class NearbySearchRequest {
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        private Double latitude;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        private Double longitude;
        @Min(1) @Max(250)
        private Double radiusKm = 20.0;
        private Long vehicleId;
        private ConnectorType connectorType;
        private String sortBy = "DISTANCE"; // DISTANCE, TRAVEL_TIME, AVAILABILITY, COST, SPEED
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChargerResponse {
        private Long id;
        private Long stationId;
        private String chargerCode;
        private ConnectorType connectorType;
        private ChargerType chargerType;
        private BigDecimal powerRatingKw;
        private ChargerStatus status;
        private BigDecimal pricePerKwh;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StationResponse {
        private Long id;
        private String name;
        private String operatorName;
        private String address;
        private String city;
        private String district;
        private String state;
        private String postalCode;
        private Double latitude;
        private Double longitude;
        private String contactInfo;
        private String operatingHours;
        private StationStatus status;
        private String facilities;
        private BigDecimal basePricePerKwh;
        private Boolean isSampleData;
        private Integer totalChargers;
        private Integer availableChargers;
        private Integer occupiedChargers;
        private Integer reservedChargers;
        private Integer outOfServiceChargers;
        private Integer activeQueueCount;
        private Integer estimatedWaitMinutes;
        private Double maxPowerKw;
        private Double haversineDistanceKm;
        private Double roadDistanceKm;
        private Integer estimatedTravelMinutes;
        private Boolean compatibleWithVehicle;
        private Integer compatibleAvailableChargers;
        private List<ChargerResponse> chargers;
        private LocalDateTime updatedAt;
    }
}
