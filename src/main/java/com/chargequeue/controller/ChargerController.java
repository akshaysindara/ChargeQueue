package com.chargequeue.controller;

import com.chargequeue.dto.StationDtos;
import com.chargequeue.service.ChargerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chargers")
@RequiredArgsConstructor
public class ChargerController {

    private final ChargerService chargerService;

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StationDtos.ChargerResponse> updateChargerStatus(
            @PathVariable Long id,
            @Valid @RequestBody StationDtos.ChargerStatusUpdateRequest request) {
        return ResponseEntity.ok(chargerService.updateChargerStatus(id, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCharger(@PathVariable Long id) {
        chargerService.deleteCharger(id);
        return ResponseEntity.noContent().build();
    }
}
