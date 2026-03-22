package com.peraxis.admin.document;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Support ticket stored in MongoDB — allows nested conversation messages
 * with rich metadata (attachments, internal notes).
 */
@Document(collection = "support_tickets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SupportTicket {

    @Id
    private String id;

    @Indexed
    private String userId;
    private String userEmail;
    private String userName;

    private String subject;
    private String description;   // initial message

    private TicketStatus status   = TicketStatus.OPEN;
    private TicketPriority priority = TicketPriority.MEDIUM;
    private TicketCategory category = TicketCategory.GENERAL;

    @Indexed
    private String assignedAdminId;
    private String assignedAdminName;

    private List<TicketMessage> messages;

    private Map<String, Object> metadata;   // orderId, productId etc.
    private String orderReference;

    private int satisfactionScore;         // 1-5 set on ticket close
    private String satisfactionComment;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant resolvedAt;
    private Instant closedAt;

    // ── Nested types ──────────────────────────────────────

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TicketMessage {
        private String  id;
        private String  senderId;      // userId or adminId
        private String  senderName;
        private String  senderRole;    // CUSTOMER | ADMIN
        private String  message;
        private boolean isInternal;    // internal notes hidden from customer
        private List<String> attachments;
        private Instant sentAt;
    }

    public enum TicketStatus   { OPEN, IN_PROGRESS, AWAITING_CUSTOMER, RESOLVED, CLOSED }
    public enum TicketPriority { LOW, MEDIUM, HIGH, URGENT }
    public enum TicketCategory { GENERAL, ORDER, PAYMENT, PRODUCT, ACCOUNT, TECHNICAL, REFUND }
}
