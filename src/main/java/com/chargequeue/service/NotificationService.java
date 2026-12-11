package com.chargequeue.service;

import com.chargequeue.dto.AdminDtos;
import com.chargequeue.entity.Notification;
import com.chargequeue.entity.User;
import com.chargequeue.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final WebSocketBroadcastService webSocketBroadcastService;

    @Transactional
    public void sendNotification(User user, String title, String message, String type) {
        Notification saved = notificationRepository.save(Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .build());

        AdminDtos.NotificationResponse dto = toResponse(saved);
        webSocketBroadcastService.broadcastUserNotification(user.getId(), dto);
    }

    public List<AdminDtos.NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(list);
    }

    private AdminDtos.NotificationResponse toResponse(Notification n) {
        return AdminDtos.NotificationResponse.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .isRead(n.getIsRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
