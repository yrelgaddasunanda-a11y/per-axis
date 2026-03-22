package com.peraxis.order.kafka;

import com.peraxis.order.repository.OrderRepository;
import com.peraxis.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Listens to payment.success and payment.failed events from payment-service.
 * On success → confirmOrder; on failure → cancelOrder (releases stock).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final OrderService     orderService;
    private final OrderRepository  orderRepository;

    @KafkaListener(topics = "${app.kafka.topics.payment-success}", groupId = "order-service")
    public void onPaymentSuccess(@Payload Map<String, Object> event) {
        try {
            String orderId   = (String) event.get("orderId");
            String paymentId = (String) event.get("paymentId");
            log.info("Payment success for orderId={} paymentId={}", orderId, paymentId);
            orderService.confirmOrder(UUID.fromString(orderId), paymentId);
        } catch (Exception e) {
            log.error("Failed to process payment.success event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-failed}", groupId = "order-service")
    public void onPaymentFailed(@Payload Map<String, Object> event) {
        try {
            String orderId = (String) event.get("orderId");
            String reason  = (String) event.getOrDefault("reason", "Payment failed");
            log.info("Payment failed for orderId={}", orderId);
            orderService.cancelOrder(UUID.fromString(orderId), "Payment failed: " + reason, null, true);
        } catch (Exception e) {
            log.error("Failed to process payment.failed event: {}", e.getMessage(), e);
        }
    }
}
