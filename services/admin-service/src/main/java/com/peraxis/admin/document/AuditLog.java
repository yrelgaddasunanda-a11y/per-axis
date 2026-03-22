package com.peraxis.admin.document;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/**
 * Admin audit log — every significant admin action is recorded here.
 * Indexed for fast filtering by adminId, action, targetType, and date.
 */
@Document(collection = "audit_logs")
@CompoundIndexes({
    @CompoundIndex(name = "idx_admin_action", def = "{adminId:1, action:1}"),
    @CompoundIndex(name = "idx_target",       def = "{targetType:1, targetId:1}"),
    @CompoundIndex(name = "idx_timestamp",    def = "{createdAt:-1}")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id
    private String id;

    @Indexed
    private String adminId;
    private String adminEmail;
    private String adminName;

    /** e.g. BAN_USER, CHANGE_ORDER_STATUS, UPDATE_PRODUCT, SEND_BROADCAST */
    private String action;

    /** e.g. USER, ORDER, PRODUCT, SUPPORT_TICKET */
    private String targetType;
    private String targetId;
    private String targetSummary;   // human-readable (user email, order number, etc.)

    /** JSON snapshot of changes: {before, after} */
    private Map<String, Object> changePayload;

    private String ipAddress;
    private String userAgent;

    private Instant createdAt;
}
