package com.chargequeue.dto;

import com.chargequeue.entity.ConnectorType;
import com.chargequeue.entity.VehicleCategory;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class VehicleDtos {
    private VehicleDtos() {}

    @Data
    public static class VehicleRequest {
        @NotBlank(message = "Registration number is required")
        @Size(max = 30)
        private String registrationNumber;

        @NotBlank(message = "Manufacturer is required")
        @Size(max = 80)
        private String manufacturer;

        @NotBlank(message = "Model is required")
        @Size(max = 80)
        private String model;

        @NotNull(message = "Vehicle category is required")
        private VehicleCategory vehicleCategory;

        @NotNull(message = "Battery capacity is required")
        @DecimalMin(value = "1.0", message = "Battery capacity must be positive")
        @DecimalMax(value = "300.0")
        private BigDecimal batteryCapacityKwh;

        @NotNull(message = "Current battery percentage is required")
        @DecimalMin(value = "0.0", message = "Current battery must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Current battery must be between 0 and 100")
        private BigDecimal currentBatteryPct;

        @NotNull(message = "Desired battery percentage is required")
        @DecimalMin(value = "0.0", message = "Desired battery must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Desired battery must be between 0 and 100")
        private BigDecimal desiredBatteryPct;

        @NotNull(message = "Supported connector type is required")
        private ConnectorType supportedConnectorType;

        @NotNull(message = "Max AC power is required")
        @DecimalMin(value = "0.0")
        private BigDecimal maxAcPowerKw;

        @NotNull(message = "Max DC power is required")
        @DecimalMin(value = "0.0")
        private BigDecimal maxDcPowerKw;

        @DecimalMin(value = "5.0")
        @DecimalMax(value = "60.0")
        private BigDecimal efficiencyKwhPer100Km;
    }

    @Data
    public static class BatteryUpdateRequest {
        @NotNull
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        private BigDecimal currentBatteryPct;

        @NotNull
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        private BigDecimal desiredBatteryPct;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VehicleResponse {
        private Long id;
        private Long userId;
        private String registrationNumber;
        private String manufacturer;
        private String model;
        private VehicleCategory vehicleCategory;
        private BigDecimal batteryCapacityKwh;
        private BigDecimal currentBatteryPct;
        private BigDecimal desiredBatteryPct;
        private ConnectorType supportedConnectorType;
        private BigDecimal maxAcPowerKw;
        private BigDecimal maxDcPowerKw;
        private BigDecimal efficiencyKwhPer100Km;
        private LocalDateTime updatedAt;
    }
}
