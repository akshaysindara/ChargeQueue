package com.chargequeue.dto;

import com.chargequeue.entity.ConnectorType;
import com.chargequeue.entity.QueueStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class QueueDtos {
    private QueueDtos() {}

    @Data
    public static class JoinQueueRequest {
        @NotNull(message = "Vehicle ID is required")
        private Long vehicleId;

        @NotNull(message = "Station ID is required")
        private Long stationId;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal currentBatteryPct;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal desiredBatteryPct;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QueueEntryResponse {
        private Long id;
        private Long userId;
        private String userName;
        private Long vehicleId;
        private String vehicleLabel;
        private Long stationId;
        private String stationName;
        private ConnectorType preferredConnectorType;
        private BigDecimal batteryUrgencyPct;
        private BigDecimal desiredBatteryPct;
        private BigDecimal requiredEnergyKwh;
        private Double priorityScore;
        private Integer queuePosition;
        private Integer estimatedWaitMinutes;
        private QueueStatus status;
        private Long allocatedChargerId;
        private String allocatedChargerCode;
        private LocalDateTime joinedAt;
        private LocalDateTime allocatedAt;
    }
}
