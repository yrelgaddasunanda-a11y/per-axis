package com.peraxis.inventory.kafka;

import com.peraxis.inventory.kafka.event.OrderCreatedEvent;
import com.peraxis.inventory.kafka.event.OrderStatusEvent;
import com.peraxis.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final InventoryService inventoryService;

    /** order.created → reserve stock */
    @KafkaListener(
        topics = "${app.kafka.topics.order-created}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderCreated(ConsumerRecord<String, OrderCreatedEvent> record) {
        OrderCreatedEvent event = record.value();
        log.info("Kafka [order.created] orderId={} items={}", event.getOrderId(), event.getItems().size());
        try {
            inventoryService.reserveStock(event.getOrderId(), event.getItems());
        } catch (Exception ex) {
            log.error("Failed to reserve stock for orderId={}: {}", event.getOrderId(), ex.getMessage());
            // TODO: Publish order.stock_failed event → order-service cancels the order
        }
    }

    /** order.confirmed → confirm reservation (decrement real stock) */
    @KafkaListener(
        topics = "${app.kafka.topics.order-confirmed}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderConfirmed(ConsumerRecord<String, OrderStatusEvent> record) {
        OrderStatusEvent event = record.value();
        log.info("Kafka [order.confirmed] orderId={}", event.getOrderId());
        inventoryService.confirmReservation(event.getOrderId());
    }

    /** order.cancelled → release reservation (restore available stock) */
    @KafkaListener(
        topics = "${app.kafka.topics.order-cancelled}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderCancelled(ConsumerRecord<String, OrderStatusEvent> record) {
        OrderStatusEvent event = record.value();
        log.info("Kafka [order.cancelled] orderId={}", event.getOrderId());
        inventoryService.releaseReservation(event.getOrderId());
    }
}
