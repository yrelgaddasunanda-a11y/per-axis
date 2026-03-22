package com.peraxis.monitoring.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peraxis.monitoring.dto.AuditEventDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Publishes AuditEventDto to Kafka topic "audit.events".
 * Fire-and-forget (async), so audit logging never blocks the request thread.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditEventProducer {

    public static final String TOPIC = "audit.events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper                  objectMapper;

    @Async("auditExecutor")
    public void publish(AuditEventDto event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, event.getEntityId(), json)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("[AUDIT] Failed to publish audit event to Kafka: action={} error={}",
                                event.getAction(), ex.getMessage());
                    } else {
                        log.debug("[AUDIT] Published: action={} partition={} offset={}",
                                event.getAction(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
        } catch (Exception e) {
            log.error("[AUDIT] Serialization error for event action={}", event.getAction(), e);
        }
    }
}
