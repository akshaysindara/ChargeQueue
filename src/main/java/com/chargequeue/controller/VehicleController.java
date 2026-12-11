package com.chargequeue.controller;

import com.chargequeue.dto.VehicleDtos;
import com.chargequeue.security.UserPrincipal;
import com.chargequeue.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    @GetMapping
    public ResponseEntity<List<VehicleDtos.VehicleResponse>> listMyVehicles(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(vehicleService.getUserVehicles(principal.getId()));
    }

    @PostMapping
    public ResponseEntity<VehicleDtos.VehicleResponse> addVehicle(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody VehicleDtos.VehicleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicleService.addVehicle(principal.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<VehicleDtos.VehicleResponse> updateVehicle(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody VehicleDtos.VehicleRequest request) {
        return ResponseEntity.ok(vehicleService.updateVehicle(principal.getId(), id, request));
    }

    @PatchMapping("/{id}/battery")
    public ResponseEntity<VehicleDtos.VehicleResponse> updateBattery(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody VehicleDtos.BatteryUpdateRequest request) {
        return ResponseEntity.ok(vehicleService.updateBattery(principal.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicle(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        vehicleService.deleteVehicle(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
