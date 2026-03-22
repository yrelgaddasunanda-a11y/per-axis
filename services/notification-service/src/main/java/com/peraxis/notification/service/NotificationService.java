package com.peraxis.notification.service;

import com.peraxis.notification.entity.Notification;
import com.peraxis.notification.entity.Notification.NotificationType;
import com.peraxis.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    // ── Save in-app notification ──────────────────────────

    @Transactional
    public Notification saveNotification(UUID userId, NotificationType type,
                                         String title, String message,
                                         String data, String actionUrl) {
        Notification n = Notification.builder()
            .userId(userId)
            .type(type)
            .title(title)
            .message(message)
            .data(data)
            .actionUrl(actionUrl)
            .isRead(false)
            .build();
        return notificationRepository.save(n);
    }

    @Transactional
    public Notification saveNotification(UUID userId, NotificationType type,
                                         String title, String message) {
        return saveNotification(userId, type, title, message, null, null);
    }

    // ── Queries ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<Notification> getUserNotifications(UUID userId, int page, int size) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(
            userId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndIsRead(userId, false);
    }

    // ── Mark as read ──────────────────────────────────────

    @Transactional
    public void markAsRead(UUID notificationId, UUID userId) {
        notificationRepository.findByIdAndUserId(notificationId, userId)
            .ifPresent(n -> {
                n.setRead(true);
                n.setReadAt(Instant.now());
                notificationRepository.save(n);
            });
    }

    @Transactional
    public int markAllAsRead(UUID userId) {
        return notificationRepository.markAllRead(userId);
    }

    // ── Delete ────────────────────────────────────────────

    @Transactional
    public boolean deleteNotification(UUID notificationId, UUID userId) {
        return notificationRepository.deleteByIdAndUserId(notificationId, userId) > 0;
    }
}
