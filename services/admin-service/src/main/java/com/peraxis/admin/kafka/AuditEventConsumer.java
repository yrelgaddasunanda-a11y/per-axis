package com.peraxis.admin.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peraxis.admin.document.AuditLog;
import com.peraxis.admin.dto.AuditEventDto;
import com.peraxis.admin.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Consumes ALL audit events from topic "audit.events" (published by every service).
 * Writes them to the admin-service MongoDB audit_logs collection for the admin dashboard.
 *
 * Consumer group: admin-audit-consumer — independent of other consumers.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditEventConsumer {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper        objectMapper;

    @KafkaListener(
        topics           = "audit.events",
        groupId          = "admin-audit-consumer",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(
        ConsumerRecord<String, String> record,
        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
        @Header(KafkaHeaders.OFFSET)             long offset
    ) {
        try {
            AuditEventDto event = objectMapper.readValue(record.value(), AuditEventDto.class);

            // Build Kafka metadata map to merge into changePayload
            Map<String, Object> kafkaMeta = new HashMap<>();
            kafkaMeta.put("kafkaTopic",     record.topic());
            kafkaMeta.put("kafkaPartition", partition);
            kafkaMeta.put("kafkaOffset",    offset);
            if (event.getData() != null) {
                kafkaMeta.putAll(event.getData());
            }

            // Map AuditEventDto → AuditLog (admin-service's own MongoDB document)
            AuditLog doc = AuditLog.builder()
                    .id(event.getId())
                    .action(event.getAction())
                    // Map entity fields to the admin AuditLog schema
                    .targetType(event.getEntityType())
                    .targetId(event.getEntityId())
                    .targetSummary(event.getService() + " | userId=" + event.getUserId())
                    .ipAddress(event.getIpAddress())
                    .changePayload(kafkaMeta)
                    .createdAt(event.getTimestamp() != null ? event.getTimestamp() : Instant.now())
                    .build();

            auditLogRepository.save(doc);

            log.debug("[AUDIT-CONSUMER] Saved audit event: service={} action={} entityId={} partition={} offset={}",
                    event.getService(), event.getAction(), event.getEntityId(), partition, offset);

        } catch (Exception e) {
            log.error("[AUDIT-CONSUMER] Failed to process audit event at partition={} offset={}: {}",
                    partition, offset, e.getMessage(), e);
            // Don't rethrow — let Kafka commit the offset; bad messages go to DLQ (if configured)
        }
    }
}
