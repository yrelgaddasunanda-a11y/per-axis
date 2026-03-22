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

import java.util.Map;
import java.util.UUID;

/**
 * Listens to Kafka user.* events.
 * On failure, forwards event to DLQ for replay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventConsumer {

    private final ResendEmailService  emailService;
    private final NotificationService notificationService;
    private final EmailTemplates      templates;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String DLQ = "peraxis.dlq.user.events";

    @Value("${app.frontend-url}") private String frontendUrl;

    // ── user.registered ───────────────────────────────────

    @KafkaListener(topics = "user.registered", groupId = "notification-service")
    public void onUserRegistered(@Payload Map<String, Object> event) {
        try {
            String email     = (String) event.get("email");
            String firstName = (String) event.getOrDefault("firstName", "there");
            String token     = (String) event.get("verificationToken");
            String verifyUrl = frontendUrl + "/verify-email?token=" + token;

            String html = templates.emailVerification(firstName, verifyUrl);
            emailService.sendEmail(email, "Verify your email — Per-axis", html, "VERIFICATION");
            log.info("Verification email sent to {}", email);
        } catch (Exception e) {
            log.error("Failed to handle user.registered, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── user.verified ─────────────────────────────────────

    @KafkaListener(topics = "user.verified", groupId = "notification-service")
    public void onUserVerified(@Payload Map<String, Object> event) {
        try {
            String email     = (String) event.get("email");
            String firstName = (String) event.getOrDefault("firstName", "there");
            String userId    = (String) event.get("userId");
            String shopUrl   = frontendUrl + "/products";

            String html = templates.welcomeEmail(firstName, shopUrl);
            emailService.sendEmail(email, "Welcome to Per-axis! 🎉", html,
                "WELCOME", userId != null ? UUID.fromString(userId) : null);

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.ACCOUNT,
                    "Account Verified!", "Your account has been verified. Start shopping now!", null,
                    shopUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle user.verified, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── user.login (new device alert) ─────────────────────

    @KafkaListener(topics = "user.login", groupId = "notification-service")
    public void onUserLogin(@Payload Map<String, Object> event) {
        try {
            boolean newDevice = Boolean.TRUE.equals(event.get("newDevice"));
            if (!newDevice) return;

            String email     = (String) event.get("email");
            String firstName = (String) event.getOrDefault("firstName", "there");
            String device    = (String) event.getOrDefault("deviceInfo", "Unknown device");
            String ip        = (String) event.getOrDefault("ip", "Unknown IP");
            String time      = java.time.Instant.now().toString();
            String securityUrl = frontendUrl + "/account/security";

            String html = templates.newDeviceAlert(firstName, device, ip, time, securityUrl);
            emailService.sendEmail(email, "New sign-in detected on your Per-axis account", html, "NEW_DEVICE_ALERT");
        } catch (Exception e) {
            log.error("Failed to handle user.login, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── user.password_reset ───────────────────────────────

    @KafkaListener(topics = "user.password_reset", groupId = "notification-service")
    public void onPasswordReset(@Payload Map<String, Object> event) {
        try {
            String email     = (String) event.get("email");
            String firstName = (String) event.getOrDefault("firstName", "there");
            String token     = (String) event.get("resetToken");
            String resetUrl  = frontendUrl + "/reset-password?token=" + token;

            String html = templates.passwordReset(firstName, resetUrl);
            emailService.sendEmail(email, "Reset your Per-axis password", html, "PASSWORD_RESET");
        } catch (Exception e) {
            log.error("Failed to handle user.password_reset, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }
}
