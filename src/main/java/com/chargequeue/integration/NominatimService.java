package com.chargequeue.integration;

import com.chargequeue.config.ExternalServiceProperties;
import com.chargequeue.dto.RouteDtos;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Integrates with OpenStreetMap Nominatim for geocoding and location search.
 * Respects Nominatim usage policy by sending a configurable User-Agent and
 * provides a local Tamil Nadu city fallback when external access is unavailable.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NominatimService {

    private final RestTemplate restTemplate;
    private final ExternalServiceProperties externalProperties;

    private static final List<RouteDtos.LocationSuggestion> TN_CITY_FALLBACKS = List.of(
            RouteDtos.LocationSuggestion.builder().displayName("Chennai, Tamil Nadu, India").city("Chennai").state("Tamil Nadu").latitude(13.0827).longitude(80.2707).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Coimbatore, Tamil Nadu, India").city("Coimbatore").state("Tamil Nadu").latitude(11.0168).longitude(76.9558).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Madurai, Tamil Nadu, India").city("Madurai").state("Tamil Nadu").latitude(9.9252).longitude(78.1198).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Tiruchirappalli, Tamil Nadu, India").city("Tiruchirappalli").state("Tamil Nadu").latitude(10.7905).longitude(78.7047).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Salem, Tamil Nadu, India").city("Salem").state("Tamil Nadu").latitude(11.6643).longitude(78.1460).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Erode, Tamil Nadu, India").city("Erode").state("Tamil Nadu").latitude(11.3410).longitude(77.7172).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Tirunelveli, Tamil Nadu, India").city("Tirunelveli").state("Tamil Nadu").latitude(8.7139).longitude(77.7567).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Vellore, Tamil Nadu, India").city("Vellore").state("Tamil Nadu").latitude(12.9165).longitude(79.1325).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Thanjavur, Tamil Nadu, India").city("Thanjavur").state("Tamil Nadu").latitude(10.7870).longitude(79.1378).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Kanyakumari, Tamil Nadu, India").city("Kanyakumari").state("Tamil Nadu").latitude(8.0883).longitude(77.5385).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Hosur, Tamil Nadu, India").city("Hosur").state("Tamil Nadu").latitude(12.7409).longitude(77.8253).source("LOCAL_TN").build(),
            RouteDtos.LocationSuggestion.builder().displayName("Thoothukudi, Tamil Nadu, India").city("Thoothukudi").state("Tamil Nadu").latitude(8.7642).longitude(78.1348).source("LOCAL_TN").build()
    );

    public List<RouteDtos.LocationSuggestion> searchLocations(String query) {
        if (query == null || query.trim().length() < 2) {
            return TN_CITY_FALLBACKS;
        }
        String trimmed = query.trim();
        List<RouteDtos.LocationSuggestion> results = new ArrayList<>();

        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(externalProperties.getNominatim().getBaseUrl() + "/search")
                    .queryParam("q", trimmed + ", Tamil Nadu, India")
                    .queryParam("format", "json")
                    .queryParam("addressdetails", 1)
                    .queryParam("limit", 6)
                    .toUriString();

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", externalProperties.getNominatim().getUserAgent());
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<JsonNode> response = restTemplate.exchange(url, HttpMethod.GET, entity, JsonNode.class);
            JsonNode body = response.getBody();
            if (body != null && body.isArray()) {
                for (JsonNode item : body) {
                    String display = item.path("display_name").asText("");
                    double lat = item.path("lat").asDouble(0.0);
                    double lon = item.path("lon").asDouble(0.0);
                    JsonNode addr = item.path("address");
                    String city = addr.path("city").asText(
                            addr.path("town").asText(
                                    addr.path("county").asText("")));
                    String state = addr.path("state").asText("Tamil Nadu");
                    if (lat != 0.0 && lon != 0.0) {
                        results.add(RouteDtos.LocationSuggestion.builder()
                                .displayName(display)
                                .city(city)
                                .state(state)
                                .latitude(lat)
                                .longitude(lon)
                                .source("NOMINATIM")
                                .build());
                    }
                }
            }
        } catch (Exception ex) {
            log.warn("Nominatim lookup failed for '{}', using local Tamil Nadu fallback: {}", trimmed, ex.getMessage());
        }

        if (results.isEmpty()) {
            String lower = trimmed.toLowerCase();
            results = TN_CITY_FALLBACKS.stream()
                    .filter(c -> c.getDisplayName().toLowerCase().contains(lower)
                            || c.getCity().toLowerCase().contains(lower))
                    .toList();
        }
        return results;
    }

    public List<RouteDtos.LocationSuggestion> getTamilNaduQuickCities() {
        return TN_CITY_FALLBACKS;
    }
}
