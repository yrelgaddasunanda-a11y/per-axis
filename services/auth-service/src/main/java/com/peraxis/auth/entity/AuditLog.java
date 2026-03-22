package com.peraxis.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * JPA entity for the audit_logs table (PostgreSQL).
 * Extended with correlationId, service, data (JSONB), processingTimeMs.
 *
 * Note: partitioned tables must NOT use sequence-based IDs — UUID at app layer.
 */
@Entity
@Table(name = "audit_logs")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "service", length = 100)
    private String service;           // e.g. "auth-service"

    @Column(name = "user_id")
    private String userId;

    @Column(nullable = false, length = 100)
    private String action;            // e.g. USER_LOGIN_SUCCESS

    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;        // e.g. USER, ORDER, PRODUCT

    @Column(name = "entity_id", length = 255)
    private String entityId;

    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "correlation_id", length = 100)
    private String correlationId;

    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    private boolean success;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;

    /** Arbitrary structured metadata stored as JSONB */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> data;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
