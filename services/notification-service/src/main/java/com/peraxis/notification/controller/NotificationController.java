package com.peraxis.notification.controller;

import com.peraxis.notification.entity.Notification;
import com.peraxis.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "In-app notifications")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Get paginated notifications for the authenticated user")
    public ResponseEntity<Page<Notification>> getNotifications(
        @AuthenticationPrincipal UserDetails principal,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.ok(notificationService.getUserNotifications(userId, page, size));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get count of unread notifications")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
        @AuthenticationPrincipal UserDetails principal
    ) {
        long count = notificationService.getUnreadCount(UUID.fromString(principal.getUsername()));
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<Void> markAsRead(
        @PathVariable UUID id,
        @AuthenticationPrincipal UserDetails principal
    ) {
        notificationService.markAsRead(id, UUID.fromString(principal.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/read-all")
    @Operation(summary = "Mark ALL notifications as read")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(
        @AuthenticationPrincipal UserDetails principal
    ) {
        int count = notificationService.markAllAsRead(UUID.fromString(principal.getUsername()));
        return ResponseEntity.ok(Map.of("markedRead", count));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a notification")
    public ResponseEntity<Void> delete(
        @PathVariable UUID id,
        @AuthenticationPrincipal UserDetails principal
    ) {
        notificationService.deleteNotification(id, UUID.fromString(principal.getUsername()));
        return ResponseEntity.noContent().build();
    }
}
