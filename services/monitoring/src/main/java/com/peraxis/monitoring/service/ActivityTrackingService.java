package com.peraxis.monitoring.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

/**
 * Saves user behaviour events to MongoDB collection "user_activity".
 * Used by the AI recommendation and analytics services to understand user intent.
 *
 * All writes are async (fire-and-forget) — tracking must never block business logic.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityTrackingService {

    private static final String COLLECTION = "user_activity";

    private final MongoTemplate mongo;

    // ── Core write ────────────────────────────────────────────────────────────

    @Async("auditExecutor")
    public void track(String eventType, String userId, String sessionId, Map<String, Object> data) {
        try {
            data.put("eventType",  eventType);
            data.put("userId",     userId);
            data.put("sessionId",  sessionId);
            data.put("timestamp",  Instant.now().toString());
            mongo.insert(data, COLLECTION);
        } catch (Exception e) {
            log.warn("[ACTIVITY] Failed to save activity event type={}: {}", eventType, e.getMessage());
        }
    }

    // ── Convenience methods ───────────────────────────────────────────────────

    @Async("auditExecutor")
    public void trackProductView(String productId, String userId, String sessionId,
                                  String source, String deviceType) {
        track("PRODUCT_VIEW", userId, sessionId, new java.util.HashMap<>(Map.of(
                "productId",  productId,
                "source",     source     != null ? source     : "direct",
                "deviceType", deviceType != null ? deviceType : "web"
        )));
    }

    @Async("auditExecutor")
    public void trackSearch(String query, int resultsCount, String userId, String sessionId) {
        track("SEARCH", userId, sessionId, new java.util.HashMap<>(Map.of(
                "query",        query,
                "resultsCount", resultsCount
        )));
    }

    @Async("auditExecutor")
    public void trackAddToCart(String productId, String userId, String sessionId, int quantity) {
        track("ADD_TO_CART", userId, sessionId, new java.util.HashMap<>(Map.of(
                "productId", productId,
                "quantity",  quantity
        )));
    }

    @Async("auditExecutor")
    public void trackCheckoutInit(String userId, String sessionId, double cartValue, int itemCount) {
        track("CHECKOUT_INIT", userId, sessionId, new java.util.HashMap<>(Map.of(
                "cartValue", cartValue,
                "itemCount", itemCount
        )));
    }

    @Async("auditExecutor")
    public void trackPurchase(String orderId, String userId, String sessionId, double totalAmount) {
        track("PURCHASE", userId, sessionId, new java.util.HashMap<>(Map.of(
                "orderId",     orderId,
                "totalAmount", totalAmount
        )));
    }

    @Async("auditExecutor")
    public void trackRecommendationClick(String productId, String recommendationType,
                                          int position, String userId, String sessionId) {
        track("RECOMMENDATION_CLICK", userId, sessionId, new java.util.HashMap<>(Map.of(
                "productId",          productId,
                "recommendationType", recommendationType,
                "position",           position
        )));
    }

    @Async("auditExecutor")
    public void trackChatbotInteraction(String userId, String sessionId,
                                         int messageCount, boolean resolved, Integer rating) {
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("messageCount", messageCount);
        data.put("resolved",     resolved);
        if (rating != null) data.put("rating", rating);
        track("CHATBOT_INTERACTION", userId, sessionId, data);
    }

    @Async("auditExecutor")
    public void trackSupportTicketCreated(String ticketId, String category,
                                           String userId, String sessionId) {
        track("SUPPORT_TICKET_CREATED", userId, sessionId, new java.util.HashMap<>(Map.of(
                "ticketId", ticketId,
                "category", category
        )));
    }
}
