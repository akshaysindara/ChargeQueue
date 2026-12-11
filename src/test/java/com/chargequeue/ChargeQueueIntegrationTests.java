package com.chargequeue;

import com.chargequeue.algorithm.ChargingTimeCalculator;
import com.chargequeue.algorithm.HaversineCalculator;
import com.chargequeue.algorithm.QueuePriorityCalculator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChargeQueueIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private HaversineCalculator haversineCalculator;
    @Autowired private ChargingTimeCalculator chargingTimeCalculator;
    @Autowired private QueuePriorityCalculator queuePriorityCalculator;

    @Test
    void testHaversineAndChargingTimeAndPriorityAlgorithms() {
        // Chennai to Coimbatore ~ 420-430 km straight-line
        double dist = haversineCalculator.distanceKm(13.0827, 80.2707, 11.0168, 76.9558);
        assertThat(dist).isBetween(400.0, 460.0);

        // 40 kWh battery, 20% -> 80% = 24 kWh; 50 kW * 0.88 = 44 kW => ~33 min
        var calc = chargingTimeCalculator.calculate(40.0, 20.0, 80.0, 50.0, 0.88);
        assertThat(calc.getEnergyRequiredKwh()).isEqualTo(24.0);
        assertThat(calc.getEstimatedMinutes()).isBetween(30, 36);

        // Lower battery urgency + longer wait must yield higher priority score
        LocalDateTime now = LocalDateTime.now();
        double urgentLongWait = queuePriorityCalculator.calculatePriorityScore(10.0, 30.0, now.minusMinutes(60), now);
        double highBattShortWait = queuePriorityCalculator.calculatePriorityScore(65.0, 10.0, now.minusMinutes(5), now);
        assertThat(urgentLongWait).isGreaterThan(highBattShortWait);
    }

    @Test
    void testEndToEndDriverAndAdminWorkflowAndRbac() throws Exception {
        // 1. Register a new driver
        String registerJson = """
            {
              "fullName": "Priya Sundaram",
              "email": "priya@chargequeue.test",
              "mobileNumber": "+91-9840099999",
              "password": "Password123"
            }
            """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode regNode = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String driverToken = "Bearer " + regNode.get("token").asText();

        // 2. Verify RBAC: Driver cannot access admin dashboard
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", driverToken))
                .andExpect(status().isForbidden());

        // 3. Register EV
        String vehicleJson = """
            {
              "registrationNumber": "TN01EV9988",
              "manufacturer": "MG",
              "model": "ZS EV",
              "vehicleCategory": "SUV",
              "batteryCapacityKwh": 50.3,
              "currentBatteryPct": 25.0,
              "desiredBatteryPct": 85.0,
              "supportedConnectorType": "CCS2",
              "maxAcPowerKw": 7.4,
              "maxDcPowerKw": 50.0
            }
            """;
        MvcResult vehRes = mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson))
                .andExpect(status().isCreated())
                .andReturn();
        long vehicleId = objectMapper.readTree(vehRes.getResponse().getContentAsString()).get("id").asLong();

        // 4. Nearby search around Chennai
        String nearbyJson = """
            {
              "latitude": 13.0827,
              "longitude": 80.2707,
              "radiusKm": 30,
              "sortBy": "DISTANCE"
            }
            """;
        mockMvc.perform(post("/api/stations/nearby")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nearbyJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].city").value("Chennai"));

        // 5. Recommendation engine
        String recJson = String.format("""
            {
              "latitude": 13.0827,
              "longitude": 80.2707,
              "radiusKm": 30,
              "vehicleId": %d
            }
            """, vehicleId);
        MvcResult recRes = mockMvc.perform(post("/api/recommendations/stations")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].rank").value(1))
                .andReturn();

        JsonNode recNode = objectMapper.readTree(recRes.getResponse().getContentAsString());
        long stationId = recNode.get("recommendations").get(0).get("station").get("id").asLong();
        long chargerId = -1;
        for (JsonNode ch : recNode.get("recommendations").get(0).get("station").get("chargers")) {
            if ("CCS2".equals(ch.get("connectorType").asText()) && "AVAILABLE".equals(ch.get("status").asText())) {
                chargerId = ch.get("id").asLong();
                break;
            }
        }
        assertThat(chargerId).isPositive();

        // 6. Book slot & verify double-booking conflict protection
        String startTime = LocalDateTime.now().plusHours(1).withNano(0).toString();
        String bookingJson = String.format("""
            {
              "vehicleId": %d,
              "stationId": %d,
              "chargerId": %d,
              "startTime": "%s",
              "currentBatteryPct": 25,
              "targetBatteryPct": 85
            }
            """, vehicleId, stationId, chargerId, startTime);

        MvcResult bookRes = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isCreated())
                .andReturn();
        long bookingId = objectMapper.readTree(bookRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate overlapping booking must return 409 Conflict
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isConflict());

        // 7. Start and complete charging session
        String startSessionJson = String.format("{\"bookingId\": %d}", bookingId);
        MvcResult sessRes = mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(startSessionJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andReturn();
        long sessionId = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/sessions/" + sessionId + "/complete")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"interrupted\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 8. Admin login & dashboard verification
        String adminLogin = """
            {
              "email": "admin@chargequeue.in",
              "password": "Admin@123"
            }
            """;
        MvcResult adminRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLogin))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = "Bearer " + objectMapper.readTree(adminRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStations").value(11));
    }
}
