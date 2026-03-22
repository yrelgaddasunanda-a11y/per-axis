package com.peraxis.notification.kafka;

import com.peraxis.notification.entity.Notification.NotificationType;
import com.peraxis.notification.service.NotificationService;
import com.peraxis.notification.service.ResendEmailService;
import com.peraxis.notification.template.EmailTemplates;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Listens to Kafka order.* events:
 *  - order.created         → order confirmation email
 *  - order.confirmed       → in-app notification
 *  - order.status_updated  → status email + in-app
 *  - order.cancelled       → cancellation email + in-app
 *  - order.delivered       → delivery email + in-app + deferred review request (3 days)
 *
 * On failure, the raw event payload is forwarded to the DLQ topic for later replay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final ResendEmailService  emailService;
    private final NotificationService notificationService;
    private final EmailTemplates      templates;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String DLQ = "peraxis.dlq.order.events";

    @Value("${app.frontend-url}") private String frontendUrl;

    // ── order.created ─────────────────────────────────────

    @KafkaListener(topics = "order.created", groupId = "notification-service")
    public void onOrderCreated(@Payload Map<String, Object> event) {
        try {
            String orderNumber  = (String) event.get("orderNumber");
            String userEmail    = (String) event.get("userEmail");
            String userId       = (String) event.getOrDefault("userId", "");
            String orderDate    = java.time.Instant.now().toString().substring(0, 10);
            String trackUrl     = frontendUrl + "/orders/" + event.get("orderId");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) event.getOrDefault("items", List.of());

            BigDecimal subtotal  = parseBD(event.get("subtotal"));
            BigDecimal discount  = parseBD(event.getOrDefault("discountAmount", 0));
            BigDecimal tax       = parseBD(event.getOrDefault("taxAmount", 0));
            BigDecimal shipping  = parseBD(event.getOrDefault("shippingFee", 0));
            BigDecimal total     = parseBD(event.get("totalAmount"));
            String     address   = (String) event.getOrDefault("shippingAddress", "—");

            String html = templates.orderConfirmation(orderNumber, orderDate, items,
                subtotal, discount, tax, shipping, total, address, trackUrl);
            emailService.sendEmail(userEmail, "Order Confirmed — " + orderNumber, html,
                "ORDER_CONFIRMATION", userId.isBlank() ? null : UUID.fromString(userId));

            if (!userId.isBlank()) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.ORDER,
                    "Order Placed! 🎉",
                    "Your order #" + orderNumber + " has been placed successfully.",
                    null, trackUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle order.created, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── order.confirmed ───────────────────────────────────

    @KafkaListener(topics = "order.confirmed", groupId = "notification-service")
    public void onOrderConfirmed(@Payload Map<String, Object> event) {
        try {
            String userId       = (String) event.get("userId");
            String orderNumber  = (String) event.get("orderNumber");
            String viewOrderUrl = frontendUrl + "/orders/" + event.get("orderId");

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.ORDER,
                    "Order Confirmed ✅",
                    "Your order #" + orderNumber + " is confirmed and being prepared.",
                    null, viewOrderUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle order.confirmed, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── order.status_updated ──────────────────────────────

    @KafkaListener(topics = "order.status_updated", groupId = "notification-service")
    public void onOrderStatusUpdated(@Payload Map<String, Object> event) {
        try {
            String userId          = (String) event.get("userId");
            String userEmail       = (String) event.get("userEmail");
            String orderNumber     = (String) event.get("orderNumber");
            String newStatus       = (String) event.get("newStatus");
            String trackingNumber  = (String) event.getOrDefault("trackingNumber", "");
            String viewOrderUrl    = frontendUrl + "/orders/" + event.get("orderId");

            if (userEmail != null) {
                String html = templates.orderStatusUpdate(orderNumber, newStatus,
                    trackingNumber.isBlank() ? null : trackingNumber, null, viewOrderUrl);
                emailService.sendEmail(userEmail,
                    "Order Update — " + orderNumber + " is now " + newStatus,
                    html, "ORDER_STATUS_UPDATE",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.ORDER,
                    "Order Status: " + formatStatus(newStatus),
                    "Your order #" + orderNumber + " is now " + newStatus.toLowerCase().replace("_", " "),
                    null, viewOrderUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle order.status_updated, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── order.cancelled ───────────────────────────────────

    @KafkaListener(topics = "order.cancelled", groupId = "notification-service")
    public void onOrderCancelled(@Payload Map<String, Object> event) {
        try {
            String userId       = (String) event.get("userId");
            String userEmail    = (String) event.get("userEmail");
            String orderNumber  = (String) event.get("orderNumber");
            String reason       = (String) event.getOrDefault("reason", "As requested");
            String viewOrderUrl = frontendUrl + "/orders/" + event.get("orderId");

            if (userEmail != null) {
                String html = templates.orderStatusUpdate(orderNumber, "CANCELLED", null, null, viewOrderUrl);
                emailService.sendEmail(userEmail, "Order Cancelled — " + orderNumber,
                    html, "ORDER_CANCELLED",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.ORDER,
                    "Order Cancelled",
                    "Your order #" + orderNumber + " has been cancelled. Reason: " + reason,
                    null, viewOrderUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle order.cancelled, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── order.delivered ───────────────────────────────────

    @KafkaListener(topics = "order.delivered", groupId = "notification-service")
    public void onOrderDelivered(@Payload Map<String, Object> event) {
        try {
            String userId       = (String) event.get("userId");
            String userEmail    = (String) event.get("userEmail");
            String orderNumber  = (String) event.get("orderNumber");
            String viewOrderUrl = frontendUrl + "/orders/" + event.get("orderId");

            if (userEmail != null) {
                String html = templates.orderStatusUpdate(orderNumber, "DELIVERED", null, null, viewOrderUrl);
                emailService.sendEmail(userEmail, "Your order has been delivered! 🎉",
                    html, "ORDER_DELIVERED",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.ORDER,
                    "Order Delivered! 🎉",
                    "Your order #" + orderNumber + " has been delivered. Enjoy your purchase!",
                    null, viewOrderUrl);
            }

            // Schedule review request after 3 days
            scheduleReviewRequest(event);
        } catch (Exception e) {
            log.error("Failed to handle order.delivered, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    @Async
    protected void scheduleReviewRequest(Map<String, Object> event) {
        try {
            TimeUnit.DAYS.sleep(3);  // wait 3 days
            String userEmail   = (String) event.get("userEmail");
            String orderNumber = (String) event.get("orderNumber");
            String firstName   = (String) event.getOrDefault("firstName", "there");
            String reviewUrl   = frontendUrl + "/review";
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) event.getOrDefault("items", List.of());

            if (userEmail != null) {
                String html = templates.reviewRequest(firstName, orderNumber, items, reviewUrl);
                emailService.sendEmail(userEmail, "How was your order? ⭐ Share your review", html, "REVIEW_REQUEST");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Failed to send review request: {}", e.getMessage(), e);
        }
    }

    // ── Helpers ───────────────────────────────────────────

    private BigDecimal parseBD(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        return new BigDecimal(val.toString());
    }

    private String formatStatus(String s) {
        return s == null ? "" : s.replace("_", " ")
            .toLowerCase().substring(0, 1).toUpperCase()
            + s.replace("_", " ").toLowerCase().substring(1);
    }
}
