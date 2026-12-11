package com.chargequeue.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class AdminDtos {
    private AdminDtos() {}

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdminDashboardResponse {
        private long totalStations;
        private long openStations;
        private long totalChargers;
        private long availableChargers;
        private long occupiedChargers;
        private long reservedChargers;
        private long outOfServiceChargers;
        private long totalUsers;
        private long totalDrivers;
        private long totalVehicles;
        private long activeBookings;
        private long waitingQueueCount;
        private long activeSessions;
        private long completedSessions;
        private Map<String, Long> bookingsByStatus;
        private Map<String, Long> chargersByStatus;
        private List<StationUtilizationItem> stationUtilization;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StationUtilizationItem {
        private Long stationId;
        private String stationName;
        private String city;
        private int totalChargers;
        private int availableChargers;
        private int occupiedChargers;
        private int reservedChargers;
        private int queueCount;
        private double utilizationPct;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NotificationResponse {
        private Long id;
        private String title;
        private String message;
        private String type;
        private Boolean isRead;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AvailabilityEvent {
        private Long stationId;
        private String eventType;
        private String message;
        private LocalDateTime timestamp;
    }
}
