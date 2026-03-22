package com.peraxis.product.service;

import com.peraxis.product.document.ProductAnalytics;
import com.peraxis.product.document.UserActivity;
import com.peraxis.product.kafka.ProductEventProducer;
import com.peraxis.product.repository.CartRepository;
import com.peraxis.product.repository.ProductAnalyticsRepository;
import com.peraxis.product.repository.UserActivityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final UserActivityRepository     userActivityRepository;
    private final ProductAnalyticsRepository analyticsRepository;
    private final CartRepository             cartRepository;
    private final ProductEventProducer       eventProducer;
    private final MongoTemplate              mongoTemplate;

    /**
     * Track any user event — saves to user_activity and publishes to Kafka.
     */
    @Async
    public void trackEvent(String eventType, String productId, String userId,
                           String sessionId, Map<String, Object> metadata) {
        UserActivity activity = UserActivity.builder()
            .userId(userId)
            .sessionId(sessionId)
            .eventType(UserActivity.EventType.valueOf(eventType))
            .productId(productId)
            .metadata(metadata != null ? metadata : Map.of())
            .createdAt(Instant.now())
            .build();
        userActivityRepository.save(activity);

        // Increment today's analytics counter with atomic $inc
        LocalDate today = LocalDate.now();
        mongoTemplate.upsert(
            Query.query(Criteria.where("productId").is(productId).and("date").is(today)),
            new Update().inc(mapEventToField(eventType), 1),
            ProductAnalytics.class
        );
    }

    /**
     * Fetch analytics for a product over a date range.
     */
    public List<ProductAnalytics> getProductAnalytics(String productId, LocalDate from, LocalDate to) {
        return analyticsRepository.findByProductIdAndDateBetween(productId, from, to);
    }

    /**
     * Detect and publish abandoned cart events.
     * Runs every hour — checks carts inactive for >2 hours.
     */
    @Scheduled(fixedDelay = 3600_000)
    public void checkAbandonedCarts() {
        Instant twoHoursAgo = Instant.now().minusSeconds(7200);

        cartRepository.findAbandonedUserCarts(twoHoursAgo).forEach(cart -> {
            if (cart.getItems() != null && !cart.getItems().isEmpty()) {
                eventProducer.publishCartAbandoned(cart.getUserId(),
                    cart.getItems().size(), cart.getSubtotal());
                log.debug("Published cart.abandoned for user {}", cart.getUserId());
            }
        });
    }

    private String mapEventToField(String eventType) {
        return switch (eventType) {
            case "PRODUCT_VIEW"    -> "views";
            case "ADD_TO_CART"     -> "addToCartCount";
            case "PURCHASE"        -> "purchaseCount";
            case "ADD_TO_WISHLIST" -> "wishlistCount";
            default -> "clicks";
        };
    }
}
