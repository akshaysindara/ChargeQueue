package com.chargequeue.algorithm;

import com.chargequeue.config.QueueProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Calculates transparent, configurable priority scores for waiting EVs.
 * Higher score = higher priority.
 * Incorporates waiting-time aging to prevent starvation of lower-urgency requests.
 */
@Component
@RequiredArgsConstructor
public class QueuePriorityCalculator {

    private final QueueProperties queueProperties;

    public double calculatePriorityScore(
            double currentBatteryPct,
            double requiredEnergyKwh,
            LocalDateTime joinedAt,
            LocalDateTime now) {

        QueueProperties.Weights w = queueProperties.getWeights();

        // Battery urgency: lower battery % => higher urgency (0..100)
        double clampedBattery = Math.max(0.0, Math.min(100.0, currentBatteryPct));
        double batteryUrgencyScore = 100.0 - clampedBattery;

        // Waiting time aging score: linearly scales up to 100 at agingMaxMinutes
        long waitedMinutes = Math.max(0, Duration.between(joinedAt, now).toMinutes());
        double maxAging = Math.max(1.0, queueProperties.getAgingMaxMinutes());
        double waitingTimeScore = Math.min(100.0, (waitedMinutes / maxAging) * 100.0);

        // Charging requirement score: moderate/higher energy need normalized against 60 kWh reference
        double chargingRequirementScore = Math.min(100.0, (Math.max(0.0, requiredEnergyKwh) / 60.0) * 100.0);

        double score = (w.getBatteryUrgency() * batteryUrgencyScore)
                + (w.getWaitingTime() * waitingTimeScore)
                + (w.getChargingRequirement() * chargingRequirementScore);

        return Math.round(score * 100.0) / 100.0;
    }
}
