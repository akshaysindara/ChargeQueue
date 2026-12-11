package com.chargequeue.algorithm;

import com.chargequeue.config.RecommendationProperties;
import com.chargequeue.dto.RecommendationDtos;
import com.chargequeue.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Estimates EV energy requirement and charging duration.
 */
@Component
@RequiredArgsConstructor
public class ChargingTimeCalculator {

    private final RecommendationProperties properties;

    public RecommendationDtos.ChargingTimeResponse calculate(
            double batteryCapacityKwh,
            double currentBatteryPct,
            double targetBatteryPct,
            double chargerPowerKw,
            Double chargingEfficiency) {

        if (targetBatteryPct < currentBatteryPct) {
            throw new BadRequestException("Target battery percentage cannot be lower than current battery percentage.");
        }
        if (chargerPowerKw <= 0) {
            throw new BadRequestException("Charger power rating must be greater than zero.");
        }

        double efficiency = (chargingEfficiency != null && chargingEfficiency > 0.1 && chargingEfficiency <= 1.0)
                ? chargingEfficiency
                : properties.getDefaultChargingEfficiency();

        double energyRequiredKwh = batteryCapacityKwh * (targetBatteryPct - currentBatteryPct) / 100.0;
        double effectivePowerKw = chargerPowerKw * efficiency;
        double estimatedHours = energyRequiredKwh / effectivePowerKw;
        int totalMinutes = (int) Math.ceil(estimatedHours * 60.0);

        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;
        String formatted = hours > 0 ? String.format("%dh %dm", hours, mins) : String.format("%dm", mins);

        return RecommendationDtos.ChargingTimeResponse.builder()
                .energyRequiredKwh(round2(energyRequiredKwh))
                .effectivePowerKw(round2(effectivePowerKw))
                .estimatedHours(round2(estimatedHours))
                .estimatedMinutes(totalMinutes)
                .formattedDuration(formatted)
                .disclaimer("Approximation only. Actual charging duration depends on battery temperature, BMS charging curve (taper above 80%), and vehicle power limits.")
                .build();
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
