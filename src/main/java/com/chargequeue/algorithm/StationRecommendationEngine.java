package com.chargequeue.algorithm;

import com.chargequeue.config.RecommendationProperties;
import com.chargequeue.dto.RecommendationDtos;
import com.chargequeue.dto.StationDtos;
import com.chargequeue.entity.Charger;
import com.chargequeue.entity.ChargerStatus;
import com.chargequeue.entity.ChargerType;
import com.chargequeue.entity.ConnectorType;
import com.chargequeue.entity.StationStatus;
import com.chargequeue.entity.Vehicle;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Core intelligent station recommendation engine.
 * Eliminates closed/incompatible stations and scores candidates across 6 normalized criteria
 * using configurable weights.
 */
@Component
@RequiredArgsConstructor
public class StationRecommendationEngine {

    private final RecommendationProperties properties;
    private final ChargingTimeCalculator chargingTimeCalculator;

    public RecommendationDtos.RecommendationResult rankStations(
            List<StationDtos.StationResponse> candidates,
            Vehicle vehicle,
            ConnectorType requestedConnector,
            double batteryCapacityKwh,
            double currentBatteryPct,
            double desiredBatteryPct,
            double maxRadiusKm) {

        ConnectorType targetConnector = vehicle != null
                ? vehicle.getSupportedConnectorType()
                : requestedConnector;

        List<StationDtos.StationResponse> eligible = new ArrayList<>();
        int filteredOut = 0;

        for (StationDtos.StationResponse s : candidates) {
            if (s.getStatus() != StationStatus.OPEN) {
                filteredOut++;
                continue;
            }
            List<StationDtos.ChargerResponse> operationalCompatible = s.getChargers().stream()
                    .filter(c -> c.getStatus() != ChargerStatus.OUT_OF_SERVICE)
                    .filter(c -> targetConnector == null || c.getConnectorType() == targetConnector)
                    .toList();

            if (operationalCompatible.isEmpty()) {
                filteredOut++;
                continue;
            }
            eligible.add(s);
        }

        if (eligible.isEmpty()) {
            return RecommendationDtos.RecommendationResult.builder()
                    .recommendations(List.of())
                    .totalEvaluated(candidates.size())
                    .totalFilteredOut(filteredOut)
                    .summaryNote("No open stations with compatible operational chargers were found in the selected area.")
                    .build();
        }

        double maxPowerAcross = eligible.stream()
                .mapToDouble(s -> maxCompatiblePower(s, targetConnector, vehicle))
                .max().orElse(60.0);
        double minPrice = eligible.stream()
                .mapToDouble(s -> s.getBasePricePerKwh().doubleValue())
                .min().orElse(10.0);
        double maxPrice = eligible.stream()
                .mapToDouble(s -> s.getBasePricePerKwh().doubleValue())
                .max().orElse(25.0);

        RecommendationProperties.Weights w = properties.getWeights();
        List<RecommendationDtos.StationRecommendationResponse> scored = new ArrayList<>();

        for (StationDtos.StationResponse s : eligible) {
            double distKm = s.getRoadDistanceKm() != null ? s.getRoadDistanceKm()
                    : (s.getHaversineDistanceKm() != null ? s.getHaversineDistanceKm() : maxRadiusKm);

            // 1. Distance score (0..100, closer = higher)
            double distanceScore = Math.max(0.0, 100.0 * (1.0 - (distKm / Math.max(1.0, maxRadiusKm * 1.35))));

            // 2. Availability score (0..100, more available compatible chargers = higher)
            int compatAvail = (int) s.getChargers().stream()
                    .filter(c -> c.getStatus() == ChargerStatus.AVAILABLE)
                    .filter(c -> targetConnector == null || c.getConnectorType() == targetConnector)
                    .count();
            int compatTotal = (int) s.getChargers().stream()
                    .filter(c -> c.getStatus() != ChargerStatus.OUT_OF_SERVICE)
                    .filter(c -> targetConnector == null || c.getConnectorType() == targetConnector)
                    .count();
            double availabilityScore = compatAvail > 0
                    ? Math.min(100.0, 50.0 + (compatAvail * 25.0))
                    : Math.max(10.0, 30.0 - (s.getActiveQueueCount() != null ? s.getActiveQueueCount() * 8.0 : 0));

            // 3. Compatibility score (100 if exact match + available, 70 if match via queue)
            double compatibilityScore = compatAvail > 0 ? 100.0 : (compatTotal > 0 ? 70.0 : 0.0);

            // 4. Charging speed score (0..100 normalized to max power among candidates)
            double effectiveMaxPower = maxCompatiblePower(s, targetConnector, vehicle);
            double chargingSpeedScore = maxPowerAcross > 0 ? Math.min(100.0, (effectiveMaxPower / maxPowerAcross) * 100.0) : 50.0;

            // 5. Waiting time score (0..100, 0 wait = 100, 60+ min wait = 0)
            int waitMins = compatAvail > 0 ? 0 : (s.getEstimatedWaitMinutes() != null ? s.getEstimatedWaitMinutes() : 20);
            double waitingTimeScore = Math.max(0.0, 100.0 - (waitMins * 100.0 / 60.0));

            // 6. Cost score (0..100, lower price = higher)
            double price = s.getBasePricePerKwh().doubleValue();
            double costScore = (maxPrice - minPrice) < 0.01
                    ? 100.0
                    : 100.0 * (1.0 - ((price - minPrice) / (maxPrice - minPrice)));

            double totalScore = (w.getDistance() * distanceScore)
                    + (w.getAvailability() * availabilityScore)
                    + (w.getCompatibility() * compatibilityScore)
                    + (w.getChargingSpeed() * chargingSpeedScore)
                    + (w.getWaitingTime() * waitingTimeScore)
                    + (w.getCost() * costScore);

            totalScore = round2(totalScore);

            RecommendationDtos.ChargingTimeResponse chargeTime = chargingTimeCalculator.calculate(
                    batteryCapacityKwh,
                    currentBatteryPct,
                    desiredBatteryPct,
                    Math.max(3.3, effectiveMaxPower),
                    null
            );

            BigDecimal estEnergy = BigDecimal.valueOf(chargeTime.getEnergyRequiredKwh()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal estCost = estEnergy.multiply(s.getBasePricePerKwh()).setScale(2, RoundingMode.HALF_UP);

            String explanation = buildExplanation(distKm, compatAvail, waitMins, effectiveMaxPower, price);

            scored.add(RecommendationDtos.StationRecommendationResponse.builder()
                    .station(s)
                    .recommendationScore(totalScore)
                    .estimatedChargingMinutes(chargeTime.getEstimatedMinutes())
                    .estimatedEnergyKwh(estEnergy)
                    .estimatedCost(estCost)
                    .scoreBreakdown(RecommendationDtos.ScoreBreakdown.builder()
                            .distanceScore(round2(distanceScore))
                            .availabilityScore(round2(availabilityScore))
                            .compatibilityScore(round2(compatibilityScore))
                            .chargingSpeedScore(round2(chargingSpeedScore))
                            .waitingTimeScore(round2(waitingTimeScore))
                            .costScore(round2(costScore))
                            .build())
                    .explanation(explanation)
                    .build());
        }

        scored.sort(Comparator.comparingDouble(RecommendationDtos.StationRecommendationResponse::getRecommendationScore).reversed());
        for (int i = 0; i < scored.size(); i++) {
            scored.get(i).setRank(i + 1);
        }

        return RecommendationDtos.RecommendationResult.builder()
                .recommendations(scored)
                .totalEvaluated(candidates.size())
                .totalFilteredOut(filteredOut)
                .summaryNote(String.format("Evaluated %d stations (%d compatible & open, %d filtered out).",
                        candidates.size(), scored.size(), filteredOut))
                .build();
    }

    private double maxCompatiblePower(StationDtos.StationResponse s, ConnectorType connector, Vehicle vehicle) {
        return s.getChargers().stream()
                .filter(c -> c.getStatus() != ChargerStatus.OUT_OF_SERVICE)
                .filter(c -> connector == null || c.getConnectorType() == connector)
                .mapToDouble(c -> {
                    double p = c.getPowerRatingKw().doubleValue();
                    if (vehicle == null) return p;
                    double vehicleLimit = c.getChargerType() == ChargerType.DC
                            ? vehicle.getMaxDcPowerKw().doubleValue()
                            : vehicle.getMaxAcPowerKw().doubleValue();
                    return vehicleLimit > 0 ? Math.min(p, vehicleLimit) : p;
                })
                .max()
                .orElse(7.4);
    }

    private String buildExplanation(double distKm, int compatAvail, int waitMins, double powerKw, double price) {
        StringBuilder sb = new StringBuilder("Recommended because it is ");
        sb.append(String.format("%.1f km away", distKm));
        if (compatAvail > 0) {
            sb.append(String.format(", has %d compatible available charger%s", compatAvail, compatAvail > 1 ? "s" : ""));
        } else {
            sb.append(String.format(", has an estimated wait of %d min", waitMins));
        }
        sb.append(String.format(", supports up to %.0f kW charging, and costs ₹%.2f/kWh.", powerKw, price));
        return sb.toString();
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
