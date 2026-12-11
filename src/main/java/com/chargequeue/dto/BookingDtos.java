package com.chargequeue.dto;

import com.chargequeue.entity.BookingStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class BookingDtos {
    private BookingDtos() {}

    @Data
    public static class CreateBookingRequest {
        @NotNull(message = "Vehicle ID is required")
        private Long vehicleId;

        @NotNull(message = "Station ID is required")
        private Long stationId;

        @NotNull(message = "Charger ID is required")
        private Long chargerId;

        @NotNull(message = "Start time is required")
        private LocalDateTime startTime;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal currentBatteryPct;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal targetBatteryPct;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BookingResponse {
        private Long id;
        private String bookingReference;
        private Long userId;
        private String userName;
        private Long vehicleId;
        private String vehicleLabel;
        private Long stationId;
        private String stationName;
        private String stationCity;
        private Long chargerId;
        private String chargerCode;
        private String connectorType;
        private BigDecimal chargerPowerKw;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer estimatedDurationMinutes;
        private BigDecimal estimatedEnergyKwh;
        private BigDecimal estimatedCost;
        private BookingStatus status;
        private LocalDateTime createdAt;
    }
}
