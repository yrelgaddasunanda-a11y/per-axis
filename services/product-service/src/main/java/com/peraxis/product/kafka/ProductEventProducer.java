package com.peraxis.product.kafka;

import com.peraxis.product.document.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.product-created}")   private String topicCreated;
    @Value("${app.kafka.topics.product-updated}")   private String topicUpdated;
    @Value("${app.kafka.topics.product-deleted}")   private String topicDeleted;
    @Value("${app.kafka.topics.product-low-stock}") private String topicLowStock;
    @Value("${app.kafka.topics.product-viewed}")    private String topicViewed;
    @Value("${app.kafka.topics.cart-updated}")      private String topicCartUpdated;
    @Value("${app.kafka.topics.cart-abandoned}")    private String topicCartAbandoned;

    @Async
    public void publishProductCreated(Product product) {
        send(topicCreated, product.getId(), Map.of(
            "productId", product.getId(),
            "name",      product.getName(),
            "slug",      product.getSlug(),
            "categoryId",product.getCategoryId(),
            "brandId",   product.getBrandId(),
            "price",     product.getBasePrice(),
            "timestamp", Instant.now()
        ));
    }

    @Async
    public void publishProductUpdated(Product product) {
        send(topicUpdated, product.getId(), Map.of(
            "productId", product.getId(),
            "name",      product.getName(),
            "price",     product.getBasePrice(),
            "timestamp", Instant.now()
        ));
    }

    @Async
    public void publishProductDeleted(String productId) {
        send(topicDeleted, productId, Map.of(
            "productId", productId,
            "timestamp", Instant.now()
        ));
    }

    @Async
    public void publishLowStock(String productId, int currentStock) {
        send(topicLowStock, productId, Map.of(
            "productId",    productId,
            "currentStock", currentStock,
            "timestamp",    Instant.now()
        ));
    }

    @Async
    public void publishProductViewed(String productId, String userId, String sessionId) {
        send(topicViewed, productId, Map.of(
            "productId", productId,
            "userId",    userId    != null ? userId    : "",
            "sessionId", sessionId != null ? sessionId : "",
            "timestamp", Instant.now()
        ));
    }

    @Async
    public void publishCartUpdated(String userId, String sessionId, int itemCount) {
        send(topicCartUpdated, userId != null ? userId : sessionId, Map.of(
            "userId",    userId    != null ? userId    : "",
            "sessionId", sessionId != null ? sessionId : "",
            "itemCount", itemCount,
            "timestamp", Instant.now()
        ));
    }

    @Async
    public void publishCartAbandoned(String userId, int itemCount, BigDecimal subtotal) {
        send(topicCartAbandoned, userId, Map.of(
            "userId",    userId,
            "itemCount", itemCount,
            "subtotal",  subtotal,
            "timestamp", Instant.now()
        ));
    }

    private void send(String topic, String key, Object payload) {
        kafkaTemplate.send(topic, key, payload)
            .whenComplete((result, ex) -> {
                if (ex != null) log.error("Kafka publish to {} failed: {}", topic, ex.getMessage());
                else log.debug("Published to {} offset {}", topic,
                    result.getRecordMetadata().offset());
            });
    }
}
