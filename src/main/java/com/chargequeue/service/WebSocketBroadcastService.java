package com.chargequeue.service;

import com.chargequeue.dto.AdminDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class WebSocketBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;

    public void broadcastStationUpdate(Long stationId, String eventType, String message) {
        AdminDtos.AvailabilityEvent event = AdminDtos.AvailabilityEvent.builder()
                .stationId(stationId)
                .eventType(eventType)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
        messagingTemplate.convertAndSend("/topic/stations/" + stationId, event);
        messagingTemplate.convertAndSend("/topic/availability", event);
    }

    public void broadcastUserNotification(Long userId, AdminDtos.NotificationResponse notification) {
        messagingTemplate.convertAndSend("/topic/notifications/" + userId, notification);
    }
}
