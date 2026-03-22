package com.peraxis.inventory.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Mirrors order.created event published by order-service */
@Data @NoArgsConstructor @AllArgsConstructor
public class OrderCreatedEvent {
    private String orderId;
    private String userId;
    private List<OrderItem> items;

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class OrderItem {
        private String productId;
        private String variantId;
        private String sku;
        private int quantity;
    }
}
