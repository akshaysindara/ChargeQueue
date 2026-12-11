package com.chargequeue.dto;

import com.chargequeue.entity.SessionStatus;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class SessionDtos {
    private SessionDtos() {}

    @Data
    public static class StartSessionRequest {
        private Long bookingId;
        private Long queueEntryId;
        private Long vehicleId;
        private Long stationId;
        private Long chargerId;
    }

    @Data
    public static class CompleteSessionRequest {
        @DecimalMin("0.0")
        private BigDecimal energyDeliveredKwh;
        private Boolean interrupted = false;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChargingSessionResponse {
        private Long id;
        private Long bookingId;
        private Long queueEntryId;
        private Long userId;
        private String userName;
        private Long vehicleId;
        private String vehicleLabel;
        private Long stationId;
        private String stationName;
        private Long chargerId;
        private String chargerCode;
        private LocalDateTime startTime;
        private LocalDateTime estimatedEndTime;
        private LocalDateTime actualEndTime;
        private BigDecimal initialBatteryPct;
        private BigDecimal targetBatteryPct;
        private BigDecimal energyDeliveredKwh;
        private BigDecimal totalCost;
        private SessionStatus status;
    }
}
