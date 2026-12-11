package com.chargequeue.integration;

import com.chargequeue.algorithm.HaversineCalculator;
import com.chargequeue.config.ExternalServiceProperties;
import com.chargequeue.dto.RouteDtos;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Integrates with OSRM for road distance, travel duration, and GeoJSON polyline geometry.
 * Falls back gracefully to a Haversine-based road estimate with an explicit warning if OSRM is unavailable.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OsrmRoutingService {

    private final RestTemplate restTemplate;
    private final ExternalServiceProperties externalProperties;
    private final HaversineCalculator haversineCalculator;

    public RouteDtos.RouteResponse calculateRoute(double originLat, double originLng, double destLat, double destLng) {
        try {
            String baseUrl = externalProperties.getOsrm().getBaseUrl();
            String url = String.format("%s/route/v1/driving/%f,%f;%f,%f?overview=full&geometries=geojson",
                    baseUrl, originLng, originLat, destLng, destLat);

            JsonNode root = restTemplate.getForObject(url, JsonNode.class);
            if (root != null && "Ok".equalsIgnoreCase(root.path("code").asText())
                    && root.path("routes").isArray() && !root.path("routes").isEmpty()) {
                JsonNode route = root.path("routes").get(0);
                double distanceKm = Math.round((route.path("distance").asDouble(0.0) / 1000.0) * 100.0) / 100.0;
                int durationMinutes = (int) Math.max(1, Math.round(route.path("duration").asDouble(0.0) / 60.0));

                List<double[]> coords = new ArrayList<>();
                JsonNode geoCoords = route.path("geometry").path("coordinates");
                if (geoCoords.isArray()) {
                    for (JsonNode pt : geoCoords) {
                        double lng = pt.get(0).asDouble();
                        double lat = pt.get(1).asDouble();
                        coords.add(new double[]{lat, lng});
                    }
                }

                return RouteDtos.RouteResponse.builder()
                        .distanceKm(distanceKm)
                        .durationMinutes(durationMinutes)
                        .polylineCoordinates(coords)
                        .fallbackUsed(false)
                        .build();
            }
        } catch (Exception ex) {
            log.warn("OSRM routing unavailable, falling back to estimated road distance: {}", ex.getMessage());
        }

        // Graceful fallback: straight-line * 1.28 road winding factor at 50 km/h average
        double straightKm = haversineCalculator.distanceKm(originLat, originLng, destLat, destLng);
        double estRoadKm = Math.round(straightKm * 1.28 * 100.0) / 100.0;
        int estMinutes = (int) Math.max(1, Math.round((estRoadKm / 50.0) * 60.0));
        List<double[]> fallbackLine = List.of(
                new double[]{originLat, originLng},
                new double[]{destLat, destLng}
        );

        return RouteDtos.RouteResponse.builder()
                .distanceKm(estRoadKm)
                .durationMinutes(estMinutes)
                .polylineCoordinates(fallbackLine)
                .fallbackUsed(true)
                .warning("Live OSRM road routing service is currently unavailable. Showing estimated road distance and direct path.")
                .build();
    }
}
