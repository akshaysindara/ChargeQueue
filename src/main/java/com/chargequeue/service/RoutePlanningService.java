package com.chargequeue.service;

import com.chargequeue.algorithm.HaversineCalculator;
import com.chargequeue.algorithm.StationRecommendationEngine;
import com.chargequeue.config.RecommendationProperties;
import com.chargequeue.dto.RecommendationDtos;
import com.chargequeue.dto.RouteDtos;
import com.chargequeue.dto.StationDtos;
import com.chargequeue.entity.ChargingStation;
import com.chargequeue.entity.Vehicle;
import com.chargequeue.integration.OsrmRoutingService;
import com.chargequeue.repository.ChargingStationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoutePlanningService {

    private final OsrmRoutingService osrmRoutingService;
    private final HaversineCalculator haversineCalculator;
    private final ChargingStationRepository stationRepository;
    private final StationService stationService;
    private final VehicleService vehicleService;
    private final StationRecommendationEngine recommendationEngine;
    private final RecommendationProperties properties;

    public RouteDtos.RouteResponse calculateSingleRoute(RouteDtos.RouteRequest req) {
        return osrmRoutingService.calculateRoute(
                req.getOriginLat(), req.getOriginLng(),
                req.getDestinationLat(), req.getDestinationLng()
        );
    }

    @Transactional(readOnly = true)
    public RouteDtos.RouteChargingStopsResponse planChargingStops(
            RouteDtos.RouteChargingStopsRequest req, Long currentUserId) {

        RouteDtos.RouteResponse route = osrmRoutingService.calculateRoute(
                req.getOriginLat(), req.getOriginLng(),
                req.getDestinationLat(), req.getDestinationLng()
        );

        Vehicle vehicle = null;
        if (req.getVehicleId() != null && currentUserId != null) {
            vehicle = vehicleService.getOwnedVehicle(req.getVehicleId(), currentUserId);
        }

        double capacity = vehicle != null ? vehicle.getBatteryCapacityKwh().doubleValue()
                : (req.getBatteryCapacityKwh() != null ? req.getBatteryCapacityKwh() : 40.0);
        double currentPct = vehicle != null ? vehicle.getCurrentBatteryPct().doubleValue()
                : (req.getCurrentBatteryPct() != null ? req.getCurrentBatteryPct() : 40.0);
        double desiredPct = vehicle != null ? vehicle.getDesiredBatteryPct().doubleValue()
                : (req.getDesiredBatteryPct() != null ? req.getDesiredBatteryPct() : 80.0);
        double consumption = vehicle != null ? vehicle.getEfficiencyKwhPer100Km().doubleValue()
                : (req.getConsumptionKwhPer100Km() != null ? req.getConsumptionKwhPer100Km() : 15.0);
        double reservePct = req.getSafetyReservePct() != null
                ? req.getSafetyReservePct() : properties.getDefaultSafetyReservePct();

        double availableEnergy = capacity * (currentPct / 100.0);
        double reserveEnergy = capacity * (reservePct / 100.0);
        double usableEnergy = Math.max(0.0, availableEnergy - reserveEnergy);
        double estimatedRangeKm = Math.round((usableEnergy / Math.max(1.0, consumption)) * 100.0 * 10.0) / 10.0;

        boolean stopRequired = route.getDistanceKm() > estimatedRangeKm;
        String energyWarning = stopRequired
                ? String.format("Estimated usable range (%.1f km after %.0f%% safety reserve) is less than route distance (%.1f km). A charging stop is recommended.",
                    estimatedRangeKm, reservePct, route.getDistanceKm())
                : String.format("Estimated usable range (%.1f km after %.0f%% safety reserve) covers this %.1f km trip. Real range varies with speed, terrain, A/C, and traffic.",
                    estimatedRangeKm, reservePct, route.getDistanceKm());

        if (route.isFallbackUsed()) {
            energyWarning += " Note: Road route fallback was used, so corridor evaluation is approximate.";
        }

        // Find stations along the route corridor
        double corridorKm = properties.getRouteCorridorKm();
        List<StationDtos.StationResponse> corridorStations = new ArrayList<>();
        for (ChargingStation s : stationRepository.findAll()) {
            double distToRoute = haversineCalculator.minDistanceToPolylineKm(
                    s.getLatitude(), s.getLongitude(), route.getPolylineCoordinates());
            if (distToRoute <= corridorKm) {
                StationDtos.StationResponse dto = stationService.enrichStation(s);
                double fromOrigin = haversineCalculator.distanceKm(req.getOriginLat(), req.getOriginLng(), s.getLatitude(), s.getLongitude());
                dto.setHaversineDistanceKm(fromOrigin);
                dto.setRoadDistanceKm(Math.round((fromOrigin * 1.2) * 100.0) / 100.0);
                dto.setEstimatedTravelMinutes((int) Math.max(5, Math.round((dto.getRoadDistanceKm() / 50.0) * 60.0)));
                corridorStations.add(dto);
            }
        }

        RecommendationDtos.RecommendationResult ranked = recommendationEngine.rankStations(
                corridorStations,
                vehicle,
                req.getConnectorType(),
                capacity,
                currentPct,
                Math.max(currentPct, desiredPct),
                Math.max(50.0, route.getDistanceKm())
        );

        return RouteDtos.RouteChargingStopsResponse.builder()
                .route(route)
                .availableEnergyKwh(Math.round(availableEnergy * 100.0) / 100.0)
                .usableEnergyAfterReserveKwh(Math.round(usableEnergy * 100.0) / 100.0)
                .estimatedRangeKm(estimatedRangeKm)
                .chargingStopRequired(stopRequired)
                .energyWarning(energyWarning)
                .recommendedStops(ranked.getRecommendations())
                .build();
    }
}
