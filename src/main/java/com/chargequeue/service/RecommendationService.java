package com.chargequeue.service;

import com.chargequeue.algorithm.HaversineCalculator;
import com.chargequeue.algorithm.StationRecommendationEngine;
import com.chargequeue.dto.RecommendationDtos;
import com.chargequeue.dto.StationDtos;
import com.chargequeue.entity.ChargingStation;
import com.chargequeue.entity.Vehicle;
import com.chargequeue.exception.BadRequestException;
import com.chargequeue.integration.OsrmRoutingService;
import com.chargequeue.repository.ChargingStationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final ChargingStationRepository stationRepository;
    private final StationService stationService;
    private final VehicleService vehicleService;
    private final HaversineCalculator haversineCalculator;
    private final OsrmRoutingService osrmRoutingService;
    private final StationRecommendationEngine recommendationEngine;

    @Transactional(readOnly = true)
    public RecommendationDtos.RecommendationResult recommendStations(
            RecommendationDtos.RecommendationRequest req, Long currentUserId) {

        Vehicle vehicle = null;
        if (req.getVehicleId() != null && currentUserId != null) {
            vehicle = vehicleService.getOwnedVehicle(req.getVehicleId(), currentUserId);
        }

        double capacity = req.getBatteryCapacityKwh() != null ? req.getBatteryCapacityKwh()
                : (vehicle != null ? vehicle.getBatteryCapacityKwh().doubleValue() : 40.0);
        double currentPct = req.getCurrentBatteryPct() != null ? req.getCurrentBatteryPct()
                : (vehicle != null ? vehicle.getCurrentBatteryPct().doubleValue() : 30.0);
        double desiredPct = req.getDesiredBatteryPct() != null ? req.getDesiredBatteryPct()
                : (vehicle != null ? vehicle.getDesiredBatteryPct().doubleValue() : 80.0);

        if (desiredPct < currentPct) {
            throw new BadRequestException("Desired battery percentage cannot be lower than current battery percentage.");
        }

        double radius = req.getRadiusKm() != null ? req.getRadiusKm() : 25.0;
        List<StationDtos.StationResponse> candidates = new ArrayList<>();

        for (ChargingStation s : stationRepository.findAll()) {
            double hDist = haversineCalculator.distanceKm(req.getLatitude(), req.getLongitude(), s.getLatitude(), s.getLongitude());
            if (hDist <= radius) {
                StationDtos.StationResponse dto = stationService.enrichStation(s);
                dto.setHaversineDistanceKm(hDist);
                var route = osrmRoutingService.calculateRoute(req.getLatitude(), req.getLongitude(), s.getLatitude(), s.getLongitude());
                dto.setRoadDistanceKm(route.getDistanceKm());
                dto.setEstimatedTravelMinutes(route.getDurationMinutes());
                candidates.add(dto);
            }
        }

        return recommendationEngine.rankStations(
                candidates,
                vehicle,
                req.getConnectorType(),
                capacity,
                currentPct,
                desiredPct,
                radius
        );
    }
}
