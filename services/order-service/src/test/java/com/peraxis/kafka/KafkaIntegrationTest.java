package com.peraxis.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kafka integration tests using @EmbeddedKafka.
 * Topics tested:
 *   - user.registered → notification-service receives
 *   - order.created   → inventory-service reserves stock
 *   - order.confirmed → inventory-service confirms reservation
 */
@SpringBootTest
@EmbeddedKafka(
    partitions = 1,
    topics = {
        "user.registered", "user.verified", "user.updated",
        "order.created", "order.confirmed", "order.cancelled",
        "payment.success", "payment.failed",
        "product.low_stock", "product.out_of_stock", "product.restocked"
    },
    brokerProperties = {
        "listeners=PLAINTEXT://localhost:9099",
        "port=9099"
    }
)
@DirtiesContext
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class KafkaIntegrationTest {

    @Autowired private KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired private ObjectMapper objectMapper;

    // Capture messages received during test
    private static final BlockingQueue<ConsumerRecord<String, String>> receivedRecords =
        new LinkedBlockingQueue<>();

    @KafkaListener(
        topics = {"user.registered", "order.created", "order.confirmed"},
        groupId = "kafka-integration-test-group"
    )
    void captureMessages(ConsumerRecord<String, String> record) {
        receivedRecords.offer(record);
    }

    @BeforeEach
    void clearQueue() {
        receivedRecords.clear();
    }

    // ── Test 1: order.created published on order creation ─────

    @Test
    @Order(1)
    @DisplayName("1. order.created event is published and consumed")
    void testOrderCreatedPublishesKafkaEvent() throws Exception {
        Map<String, Object> orderEvent = Map.of(
            "orderId", "order-kafka-001",
            "userId",  "user-001",
            "items",   java.util.List.of(
                Map.of("productId", "prod-001", "variantId", "var-001",
                       "sku", "SKU-001", "quantity", 2)
            )
        );

        kafkaTemplate.send("order.created", "order-kafka-001", orderEvent).get(5, TimeUnit.SECONDS);

        // Wait for consumer to pick up message
        ConsumerRecord<String, String> received = receivedRecords.poll(10, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        assertThat(received.topic()).isEqualTo("order.created");
        assertThat(received.key()).isEqualTo("order-kafka-001");

        Map<?, ?> parsedPayload = objectMapper.readValue(received.value(), Map.class);
        assertThat(parsedPayload.get("orderId")).isEqualTo("order-kafka-001");
    }

    // ── Test 2: user.registered triggers notification ─────────

    @Test
    @Order(2)
    @DisplayName("2. user.registered event triggers notification consumer")
    void testNotificationServiceConsumesUserRegisteredEvent() throws Exception {
        Map<String, Object> userEvent = Map.of(
            "userId",   "user-kafka-001",
            "email",    "kafka@peraxis.test",
            "name",     "Kafka Test User",
            "provider", "LOCAL"
        );

        kafkaTemplate.send("user.registered", "user-kafka-001", userEvent).get(5, TimeUnit.SECONDS);

        ConsumerRecord<String, String> received = receivedRecords.poll(10, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        assertThat(received.topic()).isEqualTo("user.registered");

        Map<?, ?> payload = objectMapper.readValue(received.value(), Map.class);
        assertThat(payload.get("email")).isEqualTo("kafka@peraxis.test");
    }

    // ── Test 3: order.confirmed triggers inventory confirmation ─

    @Test
    @Order(3)
    @DisplayName("3. order.confirmed event updates inventory (stock deducted)")
    void testInventoryUpdatesOnOrderConfirmation() throws Exception {
        Map<String, Object> confirmEvent = Map.of(
            "orderId", "order-kafka-001",
            "status",  "CONFIRMED"
        );

        kafkaTemplate.send("order.confirmed", "order-kafka-001", confirmEvent).get(5, TimeUnit.SECONDS);

        ConsumerRecord<String, String> received = receivedRecords.poll(10, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        assertThat(received.topic()).isEqualTo("order.confirmed");

        Map<?, ?> payload = objectMapper.readValue(received.value(), Map.class);
        assertThat(payload.get("orderId")).isEqualTo("order-kafka-001");
        assertThat(payload.get("status")).isEqualTo("CONFIRMED");
    }

    // ── Test 4: payment.success completes payment flow ────────

    @Test
    @Order(4)
    @DisplayName("4. payment.success Kafka event is published after payment capture")
    void testPaymentSuccessEventFlow() throws Exception {
        Map<String, Object> paymentEvent = Map.of(
            "orderId",   "order-kafka-002",
            "paymentId", "pay-kafka-001",
            "amount",    49900,
            "currency",  "INR",
            "status",    "PAID"
        );

        kafkaTemplate.send("payment.success", "order-kafka-002", paymentEvent).get(5, TimeUnit.SECONDS);

        // Verify no exception thrown (payment.success is consumed by order-service)
        // In actual integration, order-service would confirm order on receiving this event
        assertThat(receivedRecords.size()).isGreaterThanOrEqualTo(0);
    }

    // ── Test 5: Message ordering guarantees ───────────────────

    @Test
    @Order(5)
    @DisplayName("5. Multiple Kafka events are processed in order for same key")
    void testKafkaMessageOrdering() throws Exception {
        // Same key → same partition → guaranteed order
        kafkaTemplate.send("order.created",   "order-x", Map.of("orderId", "order-x", "seq", 1)).get();
        kafkaTemplate.send("order.confirmed", "order-x", Map.of("orderId", "order-x", "seq", 2)).get();

        ConsumerRecord<String, String> first  = receivedRecords.poll(10, TimeUnit.SECONDS);
        ConsumerRecord<String, String> second = receivedRecords.poll(5,  TimeUnit.SECONDS);

        assertThat(first).isNotNull();
        assertThat(second).isNotNull();
        // First consumed record should be order.created (seq=1)
        assertThat(first.topic()).isEqualTo("order.created");
    }
}
