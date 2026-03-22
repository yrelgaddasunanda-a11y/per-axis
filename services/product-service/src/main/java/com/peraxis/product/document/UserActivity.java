package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/**
 * MongoDB document recording a single user behaviour event.
 * Collection: "user_activity"
 *
 * Design notes:
 * - This is an append-only event store — documents are NEVER updated.
 * - Used as training data for the AI recommendation engine.
 * - TTL index on createdAt allows automatic pruning of old raw events
 * (e.g., after 90 days) once they've been aggregated into ML features.
 * - userId is nullable: guest-session events are tracked via sessionId.
 */
@Document(collection = "user_activity")
@CompoundIndexes({
        @CompoundIndex(name = "idx_activity_user_event", def = "{'userId': 1, 'eventType': 1, 'createdAt': -1}", sparse = true),
        @CompoundIndex(name = "idx_activity_product_event", def = "{'productId': 1, 'eventType': 1, 'createdAt': -1}", sparse = true),
        @CompoundIndex(name = "idx_activity_category_event", def = "{'categoryId': 1, 'eventType': 1}", sparse = true),
        @CompoundIndex(name = "idx_activity_session", def = "{'sessionId': 1, 'createdAt': -1}"),
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserActivity {

    @Id
    private String id;

    // ── Who ──────────────────────────────────────────────
    @Indexed(sparse = true)
    private String userId; // Null for guest/anonymous events

    @Indexed
    private String sessionId; // Browser session or app session ID

    // ── What happened ────────────────────────────────────
    private EventType eventType;

    @Indexed(sparse = true)
    private String productId; // Relevant for PRODUCT_VIEW, ADD_TO_CART, etc.

    @Indexed(sparse = true)
    private String categoryId; // Relevant for category browse events

    private String searchQuery; // Relevant for SEARCH events

    /**
     * Flexible extra data bucket.
     * Examples:
     * PRODUCT_VIEW → {timeOnPage: 45, scrollDepth: 80}
     * PURCHASE → {orderId: "...", revenue: 1299.00}
     * SEARCH → {resultsCount: 24, clickPosition: 3}
     */
    @Builder.Default
    private Map<String, Object> metadata = Map.of();

    // ── Context ──────────────────────────────────────────
    private DeviceType deviceType;
    private Source source;

    private Long sessionDuration; // Seconds spent in this session so far

    // ── When ─────────────────────────────────────────────
    @CreatedDate
    @Indexed(name = "ttl_user_activity_90d", expireAfterSeconds = 7776000)
    private Instant createdAt; // TTL index target for data retention

    // ════════════════════════════════════════════════════
    // ENUMS
    // ════════════════════════════════════════════════════

    public enum EventType {
        PRODUCT_VIEW,
        PRODUCT_CLICK,
        ADD_TO_CART,
        REMOVE_FROM_CART,
        ADD_TO_WISHLIST,
        SEARCH,
        PURCHASE,
        REVIEW
    }

    public enum DeviceType {
        MOBILE, DESKTOP, TABLET
    }

    public enum Source {
        SEARCH, RECOMMENDATION, DIRECT, CATEGORY
    }
}
