package com.peraxis.monitoring.dto;

import lombok.*;
import java.time.Instant;
import java.util.Map;

/**
 * Kafka DTO published to topic "audit.events" by every service.
 * Consumed by admin-service to build the central audit log view.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditEventDto {

    private String  id;               // UUID generated at source
    private String  service;          // e.g. "auth-service"
    private String  action;           // e.g. "USER_LOGIN_SUCCESS"
    private String  entityType;       // e.g. "USER"
    private String  entityId;         // e.g. user ID or order ID
    private String  userId;
    private String  ipAddress;
    private String  userAgent;
    private String  correlationId;
    private Long    processingTimeMs;
    private boolean success;
    private String  errorMessage;     // populated only on failure
    private Map<String, Object> data; // arbitrary structured metadata
    private Instant timestamp;

    // Kafka metadata (populated by consumer)
    private String kafkaTopic;
    private Integer kafkaPartition;
    private Long    kafkaOffset;
}
