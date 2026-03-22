package com.peraxis.auth.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.user-registered}")   private String topicRegistered;
    @Value("${kafka.topics.user-verified}")     private String topicVerified;
    @Value("${kafka.topics.user-login}")        private String topicLogin;
    @Value("${kafka.topics.user-password-reset}") private String topicPasswordReset;
    @Value("${kafka.topics.user-banned}")       private String topicBanned;

    @Async
    public void publishUserRegistered(UUID userId, String email, String firstName, String token) {
        publish(topicRegistered, userId.toString(), Map.of(
            "userId",            userId,
            "email",             email,
            "firstName",         firstName,
            "verificationToken", token,
            "timestamp",         Instant.now()
        ));
    }

    @Async
    public void publishUserVerified(UUID userId, String email, String firstName) {
        publish(topicVerified, userId.toString(), Map.of(
            "userId",    userId,
            "email",     email,
            "firstName", firstName,
            "timestamp", Instant.now()
        ));
    }

    @Async
    public void publishUserLogin(UUID userId, String email, String deviceInfo, String ipAddress) {
        publish(topicLogin, userId.toString(), Map.of(
            "userId",     userId,
            "email",      email,
            "deviceInfo", deviceInfo != null ? deviceInfo : "Unknown",
            "ipAddress",  ipAddress  != null ? ipAddress  : "Unknown",
            "timestamp",  Instant.now()
        ));
    }

    @Async
    public void publishPasswordReset(UUID userId, String email) {
        publish(topicPasswordReset, userId.toString(), Map.of(
            "userId",    userId,
            "email",     email,
            "timestamp", Instant.now()
        ));
    }

    @Async
    public void publishUserBanned(UUID userId, String email, String reason) {
        publish(topicBanned, userId.toString(), Map.of(
            "userId",    userId,
            "email",     email,
            "reason",    reason != null ? reason : "",
            "timestamp", Instant.now()
        ));
    }

    private void publish(String topic, String key, Object payload) {
        kafkaTemplate.send(topic, key, payload)
            .whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish to {}: {}", topic, ex.getMessage());
                } else {
                    log.debug("Published to {} offset {}", topic,
                        result.getRecordMetadata().offset());
                }
            });
    }
}
