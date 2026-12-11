package com.chargequeue.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "chargequeue.external")
@Data
public class ExternalServiceProperties {
    private Nominatim nominatim = new Nominatim();
    private Osrm osrm = new Osrm();

    @Data
    public static class Nominatim {
        private String baseUrl = "https://nominatim.openstreetmap.org";
        private String userAgent = "ChargeQueue-EV-Platform/1.0";
        private int timeoutMs = 5000;
    }

    @Data
    public static class Osrm {
        private String baseUrl = "https://router.project-osrm.org";
        private int timeoutMs = 6000;
    }
}
