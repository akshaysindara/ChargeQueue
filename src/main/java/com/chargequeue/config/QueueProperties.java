package com.chargequeue.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "chargequeue.queue")
@Data
public class QueueProperties {
    private Weights weights = new Weights();
    private double agingMaxMinutes = 120.0;
    private int allocationHoldMinutes = 15;
    private int bookingGraceMinutes = 20;

    @Data
    public static class Weights {
        private double batteryUrgency = 0.45;
        private double waitingTime = 0.35;
        private double chargingRequirement = 0.20;
    }
}
