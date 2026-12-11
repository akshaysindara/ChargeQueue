package com.chargequeue.controller;

import com.chargequeue.dto.StationDtos;
import com.chargequeue.security.UserPrincipal;
import com.chargequeue.service.ChargerService;
import com.chargequeue.service.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stations")
@RequiredArgsConstructor
public class StationController {

    private final StationService stationService;
    private final ChargerService chargerService;

    @GetMapping
    public ResponseEntity<List<StationDtos.StationResponse>> getAllStations(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(stationService.getAllStations(q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StationDtos.StationResponse> getStation(@PathVariable Long id) {
        return ResponseEntity.ok(stationService.getStationById(id));
    }

    @PostMapping("/nearby")
    public ResponseEntity<List<StationDtos.StationResponse>> findNearby(
            @Valid @RequestBody StationDtos.NearbySearchRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal != null ? principal.getId() : null;
        return ResponseEntity.ok(stationService.findNearbyStations(request, userId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StationDtos.StationResponse> createStation(@Valid @RequestBody StationDtos.StationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stationService.createStation(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StationDtos.StationResponse> updateStation(
            @PathVariable Long id,
            @Valid @RequestBody StationDtos.StationRequest request) {
        return ResponseEntity.ok(stationService.updateStation(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteStation(@PathVariable Long id) {
        stationService.deleteStation(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/chargers")
    public ResponseEntity<List<StationDtos.ChargerResponse>> getStationChargers(@PathVariable Long id) {
        return ResponseEntity.ok(chargerService.getChargersForStation(id));
    }

    @PostMapping("/{id}/chargers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StationDtos.ChargerResponse> addCharger(
            @PathVariable Long id,
            @Valid @RequestBody StationDtos.ChargerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chargerService.addCharger(id, request));
    }
}
