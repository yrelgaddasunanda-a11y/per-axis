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
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Handles payment.success, payment.failed, payment.refunded.
 * On failure, forwards event to DLQ for replay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final ResendEmailService  emailService;
    private final NotificationService notificationService;
    private final EmailTemplates      templates;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String DLQ = "peraxis.dlq.payment.events";

    @Value("${app.frontend-url}") private String frontendUrl;

    @KafkaListener(topics = "payment.success", groupId = "notification-service")
    public void onPaymentSuccess(@Payload Map<String, Object> event) {
        try {
            String userId       = (String) event.get("userId");
            String userEmail    = (String) event.get("userEmail");
            String orderNumber  = (String) event.getOrDefault("orderNumber", "N/A");
            BigDecimal amount   = parseBD(event.get("amount"));
            String paymentId    = (String) event.getOrDefault("razorpayPaymentId", "—");
            String viewOrderUrl = frontendUrl + "/orders/" + event.get("orderId");

            if (userEmail != null) {
                String html = templates.paymentSuccess(orderNumber, amount, "Razorpay", paymentId, viewOrderUrl);
                emailService.sendEmail(userEmail, "Payment Confirmed — ₹" + amount,
                    html, "PAYMENT_SUCCESS",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.PAYMENT,
                    "Payment Successful ✅",
                    "Payment of ₹" + amount + " for order #" + orderNumber + " is confirmed.",
                    null, viewOrderUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle payment.success, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    @KafkaListener(topics = "payment.failed", groupId = "notification-service")
    public void onPaymentFailed(@Payload Map<String, Object> event) {
        try {
            String userId    = (String) event.get("userId");
            String userEmail = (String) event.get("userEmail");
            String orderId   = (String) event.get("orderId");
            String reason    = (String) event.getOrDefault("reason", "Payment was declined");
            String retryUrl  = frontendUrl + "/checkout?retry=" + orderId;

            if (userEmail != null) {
                String html = templates.orderStatusUpdate("N/A", "CANCELLED", null, null, retryUrl);
                emailService.sendEmail(userEmail, "Payment Failed — Please try again",
                    html, "PAYMENT_FAILED",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.PAYMENT,
                    "Payment Failed ❌",
                    "Your payment failed. Reason: " + reason + ". Please try again.",
                    null, retryUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle payment.failed, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    @KafkaListener(topics = "payment.refunded", groupId = "notification-service")
    public void onPaymentRefunded(@Payload Map<String, Object> event) {
        try {
            String userId       = (String) event.get("userId");
            String userEmail    = (String) event.get("userEmail");
            String firstName    = (String) event.getOrDefault("firstName", "there");
            String orderNumber  = (String) event.getOrDefault("orderNumber", "N/A");
            BigDecimal amount   = parseBD(event.get("refundAmount"));
            String refundId     = (String) event.getOrDefault("razorpayRefundId", "—");
            String reason       = (String) event.getOrDefault("refundReason", "As requested");
            String viewOrderUrl = frontendUrl + "/orders/" + event.get("orderId");

            if (userEmail != null) {
                String html = templates.refundEmail(firstName, orderNumber, amount, reason, refundId);
                emailService.sendEmail(userEmail, "Refund Initiated — ₹" + amount,
                    html, "PAYMENT_REFUNDED",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.PAYMENT,
                    "Refund Initiated 💸",
                    "Refund of ₹" + amount + " for order #" + orderNumber + " has been initiated.",
                    null, viewOrderUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle payment.refunded, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    private BigDecimal parseBD(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        return new BigDecimal(val.toString());
    }
}
