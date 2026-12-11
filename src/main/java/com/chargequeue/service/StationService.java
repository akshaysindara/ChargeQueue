package com.chargequeue.service;

import com.chargequeue.algorithm.HaversineCalculator;
import com.chargequeue.dto.StationDtos;
import com.chargequeue.entity.*;
import com.chargequeue.exception.BadRequestException;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.integration.OsrmRoutingService;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.ChargerRepository;
import com.chargequeue.repository.ChargingStationRepository;
import com.chargequeue.repository.QueueEntryRepository;
import com.chargequeue.repository.StationAvailabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StationService {

    private final ChargingStationRepository stationRepository;
    private final ChargerRepository chargerRepository;
    private final StationAvailabilityRepository availabilityRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final HaversineCalculator haversineCalculator;
    private final OsrmRoutingService osrmRoutingService;
    private final VehicleService vehicleService;
    private final EntityMapper mapper;
    private final WebSocketBroadcastService broadcastService;

    @Transactional(readOnly = true)
    public List<StationDtos.StationResponse> getAllStations(String query) {
        List<ChargingStation> stations = (query != null && !query.isBlank())
                ? stationRepository.searchStations(query.trim())
                : stationRepository.findAll();

        return stations.stream().map(this::enrichStation).toList();
    }

    @Transactional(readOnly = true)
    public StationDtos.StationResponse getStationById(Long stationId) {
        ChargingStation station = findEntityById(stationId);
        return enrichStation(station);
    }

    public ChargingStation findEntityById(Long stationId) {
        return stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found with ID: " + stationId));
    }

    @Transactional(readOnly = true)
    public List<StationDtos.StationResponse> findNearbyStations(StationDtos.NearbySearchRequest req, Long currentUserId) {
        if (req.getLatitude() == null || req.getLongitude() == null) {
            throw new BadRequestException("Valid latitude and longitude coordinates are required.");
        }

        ConnectorType targetConnector = req.getConnectorType();
        if (targetConnector == null && req.getVehicleId() != null && currentUserId != null) {
            Vehicle vehicle = vehicleService.getOwnedVehicle(req.getVehicleId(), currentUserId);
            targetConnector = vehicle.getSupportedConnectorType();
        }
        final ConnectorType filterConnector = targetConnector;
        double radiusKm = req.getRadiusKm() != null ? req.getRadiusKm() : 20.0;

        List<StationDtos.StationResponse> nearby = stationRepository.findAll().stream()
                .map(s -> {
                    double hDist = haversineCalculator.distanceKm(req.getLatitude(), req.getLongitude(), s.getLatitude(), s.getLongitude());
                    if (hDist > radiusKm) {
                        return null;
                    }
                    StationDtos.StationResponse dto = enrichStation(s);
                    dto.setHaversineDistanceKm(hDist);

                    // Compute road distance for nearby matches (limit OSRM calls to reasonable radius results)
                    var route = osrmRoutingService.calculateRoute(req.getLatitude(), req.getLongitude(), s.getLatitude(), s.getLongitude());
                    dto.setRoadDistanceKm(route.getDistanceKm());
                    dto.setEstimatedTravelMinutes(route.getDurationMinutes());

                    if (filterConnector != null) {
                        int compatAvail = (int) dto.getChargers().stream()
                                .filter(c -> c.getConnectorType() == filterConnector && c.getStatus() == ChargerStatus.AVAILABLE)
                                .count();
                        boolean hasCompat = dto.getChargers().stream()
                                .anyMatch(c -> c.getConnectorType() == filterConnector && c.getStatus() != ChargerStatus.OUT_OF_SERVICE);
                        dto.setCompatibleWithVehicle(hasCompat);
                        dto.setCompatibleAvailableChargers(compatAvail);
                    } else {
                        dto.setCompatibleWithVehicle(dto.getTotalChargers() > 0);
                        dto.setCompatibleAvailableChargers(dto.getAvailableChargers());
                    }
                    return dto;
                })
                .filter(s -> s != null)
                .toList();

        Comparator<StationDtos.StationResponse> comparator = switch (req.getSortBy() != null ? req.getSortBy().toUpperCase() : "DISTANCE") {
            case "TRAVEL_TIME" -> Comparator.comparing(StationDtos.StationResponse::getEstimatedTravelMinutes, Comparator.nullsLast(Comparator.naturalOrder()));
            case "AVAILABILITY" -> Comparator.comparing(StationDtos.StationResponse::getCompatibleAvailableChargers, Comparator.nullsLast(Comparator.reverseOrder()));
            case "COST" -> Comparator.comparing(StationDtos.StationResponse::getBasePricePerKwh, Comparator.nullsLast(Comparator.naturalOrder()));
            case "SPEED" -> Comparator.comparing(StationDtos.StationResponse::getMaxPowerKw, Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparing(StationDtos.StationResponse::getHaversineDistanceKm, Comparator.nullsLast(Comparator.naturalOrder()));
        };

        return nearby.stream().sorted(comparator).toList();
    }

    @Transactional
    public StationDtos.StationResponse createStation(StationDtos.StationRequest req) {
        ChargingStation station = ChargingStation.builder()
                .name(req.getName().trim())
                .operatorName(req.getOperatorName().trim())
                .address(req.getAddress().trim())
                .city(req.getCity().trim())
                .district(req.getDistrict().trim())
                .state(req.getState() != null ? req.getState().trim() : "Tamil Nadu")
                .postalCode(req.getPostalCode().trim())
                .latitude(req.getLatitude())
                .longitude(req.getLongitude())
                .contactInfo(req.getContactInfo())
                .operatingHours(req.getOperatingHours() != null ? req.getOperatingHours() : "24x7")
                .status(req.getStatus() != null ? req.getStatus() : StationStatus.OPEN)
                .facilities(req.getFacilities())
                .basePricePerKwh(req.getBasePricePerKwh())
                .isSampleData(req.getIsSampleData() != null ? req.getIsSampleData() : true)
                .build();

        ChargingStation saved = stationRepository.save(station);
        refreshStationAvailability(saved.getId());
        return enrichStation(saved);
    }

    @Transactional
    public StationDtos.StationResponse updateStation(Long id, StationDtos.StationRequest req) {
        ChargingStation station = findEntityById(id);
        station.setName(req.getName().trim());
        station.setOperatorName(req.getOperatorName().trim());
        station.setAddress(req.getAddress().trim());
        station.setCity(req.getCity().trim());
        station.setDistrict(req.getDistrict().trim());
        if (req.getState() != null) station.setState(req.getState().trim());
        station.setPostalCode(req.getPostalCode().trim());
        station.setLatitude(req.getLatitude());
        station.setLongitude(req.getLongitude());
        station.setContactInfo(req.getContactInfo());
        if (req.getOperatingHours() != null) station.setOperatingHours(req.getOperatingHours());
        if (req.getStatus() != null) station.setStatus(req.getStatus());
        station.setFacilities(req.getFacilities());
        station.setBasePricePerKwh(req.getBasePricePerKwh());

        ChargingStation saved = stationRepository.save(station);
        broadcastService.broadcastStationUpdate(saved.getId(), "STATION_UPDATED", "Station details updated.");
        return enrichStation(saved);
    }

    @Transactional
    public void deleteStation(Long id) {
        ChargingStation station = findEntityById(id);
        stationRepository.delete(station);
    }

    @Transactional
    public StationAvailability refreshStationAvailability(Long stationId) {
        ChargingStation station = findEntityById(stationId);
        List<Charger> chargers = chargerRepository.findByStationIdOrderByChargerCodeAsc(stationId);
        int total = chargers.size();
        int available = (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.AVAILABLE).count();
        int occupied = (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.OCCUPIED).count();
        int reserved = (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.RESERVED).count();
        int oos = (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.OUT_OF_SERVICE).count();
        int queueCount = (int) queueEntryRepository.countByStationIdAndStatus(stationId, QueueStatus.WAITING);
        int estWait = available > 0 ? 0 : Math.max(15, (queueCount + 1) * 20);

        StationAvailability avail = availabilityRepository.findByStationId(stationId)
                .orElseGet(() -> StationAvailability.builder().station(station).build());
        avail.setTotalChargers(total);
        avail.setAvailableChargers(available);
        avail.setOccupiedChargers(occupied);
        avail.setReservedChargers(reserved);
        avail.setOutOfServiceChargers(oos);
        avail.setActiveQueueCount(queueCount);
        avail.setEstimatedWaitMinutes(estWait);

        return availabilityRepository.save(avail);
    }

    public StationDtos.StationResponse enrichStation(ChargingStation s) {
        List<Charger> chargers = chargerRepository.findByStationIdOrderByChargerCodeAsc(s.getId());
        StationAvailability avail = availabilityRepository.findByStationId(s.getId()).orElse(null);
        return mapper.toStationResponse(s, chargers, avail);
    }
}
