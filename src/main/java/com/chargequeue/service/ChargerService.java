package com.chargequeue.service;

import com.chargequeue.dto.StationDtos;
import com.chargequeue.entity.Charger;
import com.chargequeue.entity.ChargerStatus;
import com.chargequeue.entity.ChargingStation;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.ChargerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChargerService {

    private final ChargerRepository chargerRepository;
    private final StationService stationService;
    private final QueueService queueService;
    private final EntityMapper mapper;
    private final WebSocketBroadcastService broadcastService;

    public List<StationDtos.ChargerResponse> getChargersForStation(Long stationId) {
        stationService.findEntityById(stationId);
        return chargerRepository.findByStationIdOrderByChargerCodeAsc(stationId)
                .stream()
                .map(mapper::toChargerResponse)
                .toList();
    }

    @Transactional
    public StationDtos.ChargerResponse addCharger(Long stationId, StationDtos.ChargerRequest req) {
        ChargingStation station = stationService.findEntityById(stationId);
        Charger charger = Charger.builder()
                .station(station)
                .chargerCode(req.getChargerCode().trim().toUpperCase())
                .connectorType(req.getConnectorType())
                .chargerType(req.getChargerType())
                .powerRatingKw(req.getPowerRatingKw())
                .status(req.getStatus() != null ? req.getStatus() : ChargerStatus.AVAILABLE)
                .pricePerKwh(req.getPricePerKwh())
                .build();

        Charger saved = chargerRepository.save(charger);
        stationService.refreshStationAvailability(stationId);
        broadcastService.broadcastStationUpdate(stationId, "CHARGER_ADDED", "New charger " + saved.getChargerCode() + " added.");
        return mapper.toChargerResponse(saved);
    }

    @Transactional
    public StationDtos.ChargerResponse updateChargerStatus(Long chargerId, ChargerStatus status) {
        Charger charger = chargerRepository.findById(chargerId)
                .orElseThrow(() -> new ResourceNotFoundException("Charger not found with ID: " + chargerId));
        charger.setStatus(status);
        Charger saved = chargerRepository.save(charger);
        Long stationId = saved.getStation().getId();

        if (status == ChargerStatus.AVAILABLE) {
            queueService.allocateNextEligible(stationId, saved.getId());
        }

        stationService.refreshStationAvailability(stationId);
        broadcastService.broadcastStationUpdate(stationId, "CHARGER_STATUS_CHANGED",
                "Charger " + saved.getChargerCode() + " is now " + saved.getStatus());
        return mapper.toChargerResponse(saved);
    }

    @Transactional
    public void deleteCharger(Long chargerId) {
        Charger charger = chargerRepository.findById(chargerId)
                .orElseThrow(() -> new ResourceNotFoundException("Charger not found with ID: " + chargerId));
        Long stationId = charger.getStation().getId();
        chargerRepository.delete(charger);
        stationService.refreshStationAvailability(stationId);
        broadcastService.broadcastStationUpdate(stationId, "CHARGER_REMOVED", "Charger removed.");
    }
}
