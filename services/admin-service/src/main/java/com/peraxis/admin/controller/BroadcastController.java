package com.peraxis.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/admin/broadcast")
@RequiredArgsConstructor
@Tag(name = "Broadcast", description = "Send bulk email broadcasts to audience segments")
public class BroadcastController {

    @PersistenceContext private EntityManager em;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${spring.application.name}") private String appName;

    /**
     * Sends a broadcast email to a target audience.
     * Queries eligible user emails from PostgreSQL and publishes
     * a notification.broadcast Kafka event for notification-service to process.
     *
     * targetAudience:
     *   ALL             → all non-banned users
     *   VERIFIED        → email-verified users only
     *   ACTIVE_7DAYS    → users who logged in within 7 days
     */
    @PostMapping("/email")
    @Operation(summary = "Broadcast email to audience segment (ALL/VERIFIED/ACTIVE_7DAYS)")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> broadcastEmail(
        @RequestBody Map<String, Object> body
    ) {
        String subject       = (String) body.get("subject");
        String htmlBody      = (String) body.get("htmlBody");
        String targetAudience = (String) body.getOrDefault("targetAudience", "VERIFIED");

        if (subject == null || htmlBody == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "subject and htmlBody are required"));
        }

        // ── Fetch target email list ────────────────────────
        String sql = switch (targetAudience) {
            case "ALL"         -> "SELECT email FROM users WHERE is_banned = false AND is_active = true";
            case "VERIFIED"    -> "SELECT email FROM users WHERE email_verified = true AND is_banned = false";
            case "ACTIVE_7DAYS"-> "SELECT email FROM users WHERE last_login_at >= NOW() - INTERVAL '7 days' AND is_banned = false";
            default            -> "SELECT email FROM users WHERE email_verified = true AND is_banned = false";
        };

        @SuppressWarnings("unchecked")
        List<String> emails = em.createNativeQuery(sql).getResultList();

        // ── Publish to Kafka in batches ────────────────────
        int batchSize  = 100;
        int totalBatches = (int) Math.ceil((double) emails.size() / batchSize);

        for (int i = 0; i < emails.size(); i += batchSize) {
            List<String> batch = emails.subList(i, Math.min(i + batchSize, emails.size()));
            kafkaTemplate.send("notification.broadcast", UUID.randomUUID().toString(), Map.of(
                "subject",    subject,
                "htmlBody",   htmlBody,
                "recipients", batch,
                "sentAt",     Instant.now().toString(),
                "batchIndex", i / batchSize + 1,
                "totalBatches", totalBatches
            ));
        }

        return ResponseEntity.accepted().body(Map.of(
            "message",        "Broadcast queued",
            "recipientCount", emails.size(),
            "audience",       targetAudience,
            "totalBatches",   totalBatches
        ));
    }
}
