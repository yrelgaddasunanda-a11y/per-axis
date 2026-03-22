package com.peraxis.order.kafka;

import com.peraxis.order.entity.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.order-created}")         private String topicCreated;
    @Value("${app.kafka.topics.order-confirmed}")        private String topicConfirmed;
    @Value("${app.kafka.topics.order-cancelled}")        private String topicCancelled;
    @Value("${app.kafka.topics.order-status-updated}")   private String topicStatusUpdated;
    @Value("${app.kafka.topics.order-delivered}")        private String topicDelivered;

    @Async public void publishOrderCreated(Order order) {
        send(topicCreated, order.getId().toString(), Map.of(
            "orderId",     order.getId(),
            "orderNumber", order.getOrderNumber(),
            "userId",      order.getUserId(),
            "totalAmount", order.getTotalAmount(),
            "itemCount",   order.getItems().size(),
            "timestamp",   Instant.now()
        ));
    }

    @Async public void publishOrderConfirmed(Order order) {
        send(topicConfirmed, order.getId().toString(), Map.of(
            "orderId",     order.getId(),
            "orderNumber", order.getOrderNumber(),
            "userId",      order.getUserId(),
            "paymentId",   order.getPaymentId(),
            "totalAmount", order.getTotalAmount(),
            "timestamp",   Instant.now()
        ));
    }

    @Async public void publishOrderCancelled(Order order, String reason) {
        send(topicCancelled, order.getId().toString(), Map.of(
            "orderId",     order.getId(),
            "orderNumber", order.getOrderNumber(),
            "userId",      order.getUserId(),
            "reason",      reason != null ? reason : "",
            "wasPaid",     order.getPaymentStatus() == Order.PaymentStatus.REFUNDED,
            "timestamp",   Instant.now()
        ));
    }

    @Async public void publishStatusUpdated(Order order) {
        send(topicStatusUpdated, order.getId().toString(), Map.of(
            "orderId",       order.getId(),
            "orderNumber",   order.getOrderNumber(),
            "userId",        order.getUserId(),
            "newStatus",     order.getStatus().name(),
            "trackingNumber",order.getTrackingNumber() != null ? order.getTrackingNumber() : "",
            "timestamp",     Instant.now()
        ));
    }

    @Async public void publishOrderDelivered(Order order) {
        send(topicDelivered, order.getId().toString(), Map.of(
            "orderId",     order.getId(),
            "orderNumber", order.getOrderNumber(),
            "userId",      order.getUserId(),
            "deliveredAt", order.getDeliveredAt(),
            "timestamp",   Instant.now()
        ));
    }

    private void send(String topic, String key, Object payload) {
        kafkaTemplate.send(topic, key, payload)
            .whenComplete((r, ex) -> {
                if (ex != null) log.error("Kafka publish to {} failed: {}", topic, ex.getMessage());
                else log.debug("Published to {} offset {}", topic, r.getRecordMetadata().offset());
            });
    }
}
