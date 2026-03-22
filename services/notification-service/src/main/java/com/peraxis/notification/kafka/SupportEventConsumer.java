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

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

/**
 * Handles support_ticket.created and support_ticket.replied events.
 * On failure, forwards event to DLQ for replay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SupportEventConsumer {

    private final ResendEmailService  emailService;
    private final NotificationService notificationService;
    private final EmailTemplates      templates;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String DLQ = "peraxis.dlq.support.events";

    @Value("${app.frontend-url}")  private String frontendUrl;
    @Value("${app.admin-emails}")  private String adminEmails;

    @KafkaListener(topics = "support_ticket.created", groupId = "notification-service")
    public void onTicketCreated(@Payload Map<String, Object> event) {
        try {
            String userId      = (String) event.get("userId");
            String userEmail   = (String) event.get("userEmail");
            String firstName   = (String) event.getOrDefault("firstName", "there");
            String ticketId    = (String) event.get("ticketId");
            String subject     = (String) event.getOrDefault("subject", "Your inquiry");
            String ticketUrl   = frontendUrl + "/support/tickets/" + ticketId;

            if (userEmail != null) {
                String html = templates.supportTicketCreated(firstName, ticketId, subject, ticketUrl);
                emailService.sendEmail(userEmail, "Support Ticket Created — #" + ticketId,
                    html, "SUPPORT_TICKET_CREATED",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.SUPPORT,
                    "Support Ticket Created",
                    "Ticket #" + ticketId + " has been created. We'll respond within 24 hours.",
                    null, ticketUrl);
            }

            String adminTicketUrl = frontendUrl + "/admin/support/" + ticketId;
            String adminHtml = templates.supportTicketCreated("Admin", ticketId, subject, adminTicketUrl);
            Arrays.stream(adminEmails.split(","))
                .map(String::trim)
                .filter(e -> !e.isBlank())
                .forEach(adminEmail ->
                    emailService.sendEmail(adminEmail, "New Support Ticket #" + ticketId + ": " + subject,
                        adminHtml, "SUPPORT_TICKET_ADMIN_NOTIFY"));
        } catch (Exception e) {
            log.error("Failed to handle support_ticket.created, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    @KafkaListener(topics = "support_ticket.replied", groupId = "notification-service")
    public void onTicketReplied(@Payload Map<String, Object> event) {
        try {
            String userId      = (String) event.get("recipientUserId");
            String recipEmail  = (String) event.get("recipientEmail");
            String firstName   = (String) event.getOrDefault("firstName", "there");
            String ticketId    = (String) event.get("ticketId");
            String replyMsg    = (String) event.getOrDefault("replyMessage", "You have a new reply.");
            String ticketUrl   = frontendUrl + "/support/tickets/" + ticketId;

            if (recipEmail != null) {
                String html = templates.supportTicketReply(firstName, ticketId, replyMsg, ticketUrl);
                emailService.sendEmail(recipEmail, "New Reply on Ticket #" + ticketId,
                    html, "SUPPORT_TICKET_REPLY",
                    userId != null ? UUID.fromString(userId) : null);
            }

            if (userId != null) {
                notificationService.saveNotification(UUID.fromString(userId), NotificationType.SUPPORT,
                    "Reply on Ticket #" + ticketId,
                    replyMsg.length() > 100 ? replyMsg.substring(0, 100) + "..." : replyMsg,
                    null, ticketUrl);
            }
        } catch (Exception e) {
            log.error("Failed to handle support_ticket.replied, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }
}
