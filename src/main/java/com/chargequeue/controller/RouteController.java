package com.chargequeue.controller;

import com.chargequeue.dto.RouteDtos;
import com.chargequeue.integration.NominatimService;
import com.chargequeue.security.UserPrincipal;
import com.chargequeue.service.RoutePlanningService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class RouteController {

    private final RoutePlanningService routePlanningService;
    private final NominatimService nominatimService;

    @PostMapping("/api/routes/calculate")
    public ResponseEntity<RouteDtos.RouteResponse> calculateRoute(@Valid @RequestBody RouteDtos.RouteRequest request) {
        return ResponseEntity.ok(routePlanningService.calculateSingleRoute(request));
    }

    @PostMapping("/api/routes/charging-stops")
    public ResponseEntity<RouteDtos.RouteChargingStopsResponse> planChargingStops(
            @Valid @RequestBody RouteDtos.RouteChargingStopsRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal != null ? principal.getId() : null;
        return ResponseEntity.ok(routePlanningService.planChargingStops(request, userId));
    }

    @GetMapping("/api/locations/search")
    public ResponseEntity<List<RouteDtos.LocationSuggestion>> searchLocations(@RequestParam String q) {
        return ResponseEntity.ok(nominatimService.searchLocations(q));
    }

    @GetMapping("/api/locations/cities")
    public ResponseEntity<List<RouteDtos.LocationSuggestion>> getQuickCities() {
        return ResponseEntity.ok(nominatimService.getTamilNaduQuickCities());
    }
}
