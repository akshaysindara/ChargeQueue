package com.chargequeue.controller;

import com.chargequeue.algorithm.ChargingTimeCalculator;
import com.chargequeue.dto.RecommendationDtos;
import com.chargequeue.security.UserPrincipal;
import com.chargequeue.service.RecommendationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final ChargingTimeCalculator chargingTimeCalculator;

    @PostMapping("/api/recommendations/stations")
    public ResponseEntity<RecommendationDtos.RecommendationResult> recommendStations(
            @Valid @RequestBody RecommendationDtos.RecommendationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal != null ? principal.getId() : null;
        return ResponseEntity.ok(recommendationService.recommendStations(request, userId));
    }

    @PostMapping("/api/calculator/charging-time")
    public ResponseEntity<RecommendationDtos.ChargingTimeResponse> calculateChargingTime(
            @Valid @RequestBody RecommendationDtos.ChargingTimeRequest request) {
        return ResponseEntity.ok(chargingTimeCalculator.calculate(
                request.getBatteryCapacityKwh(),
                request.getCurrentBatteryPct(),
                request.getTargetBatteryPct(),
                request.getChargerPowerKw(),
                request.getChargingEfficiency()
        ));
    }
}
