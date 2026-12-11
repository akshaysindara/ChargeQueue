package com.chargequeue.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "chargequeue.recommendation")
@Data
public class RecommendationProperties {
    private Weights weights = new Weights();
    private double defaultChargingEfficiency = 0.88;
    private double defaultSafetyReservePct = 15.0;
    private double routeCorridorKm = 15.0;

    @Data
    public static class Weights {
        private double distance = 0.25;
        private double availability = 0.25;
        private double compatibility = 0.15;
        private double chargingSpeed = 0.15;
        private double waitingTime = 0.10;
        private double cost = 0.10;
    }
}
