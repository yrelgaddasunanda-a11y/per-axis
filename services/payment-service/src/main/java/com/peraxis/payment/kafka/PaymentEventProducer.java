package com.peraxis.payment.kafka;

import com.peraxis.payment.entity.Payment;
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
public class PaymentEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.payment-initiated}")  private String topicInitiated;
    @Value("${app.kafka.topics.payment-success}")    private String topicSuccess;
    @Value("${app.kafka.topics.payment-failed}")     private String topicFailed;
    @Value("${app.kafka.topics.payment-refunded}")   private String topicRefunded;

    @Async
    public void publishPaymentInitiated(Payment p) {
        send(topicInitiated, p.getId().toString(), Map.of(
            "paymentId",       p.getId(),
            "orderId",         p.getOrderId(),
            "userId",          p.getUserId(),
            "razorpayOrderId", p.getRazorpayOrderId(),
            "amount",          p.getAmount(),
            "currency",        p.getCurrency(),
            "timestamp",       Instant.now()
        ));
    }

    @Async
    public void publishPaymentSuccess(Payment p) {
        send(topicSuccess, p.getOrderId().toString(), Map.of(
            "paymentId",        p.getId(),
            "orderId",          p.getOrderId(),
            "userId",           p.getUserId(),
            "razorpayPaymentId",p.getRazorpayPaymentId(),
            "amount",           p.getAmount(),
            "paidAt",           p.getPaidAt(),
            "timestamp",        Instant.now()
        ));
    }

    @Async
    public void publishPaymentFailed(Payment p) {
        send(topicFailed, p.getOrderId().toString(), Map.of(
            "paymentId",    p.getId(),
            "orderId",      p.getOrderId(),
            "userId",       p.getUserId(),
            "reason",       p.getFailureReason() != null ? p.getFailureReason() : "Unknown",
            "timestamp",    Instant.now()
        ));
    }

    @Async
    public void publishPaymentRefunded(Payment p) {
        send(topicRefunded, p.getOrderId().toString(), Map.of(
            "paymentId",        p.getId(),
            "orderId",          p.getOrderId(),
            "userId",           p.getUserId(),
            "razorpayRefundId", p.getRazorpayRefundId(),
            "refundAmount",     p.getRefundAmount(),
            "refundReason",     p.getRefundReason() != null ? p.getRefundReason() : "",
            "timestamp",        Instant.now()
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
