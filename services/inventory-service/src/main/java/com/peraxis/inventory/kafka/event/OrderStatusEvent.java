package com.peraxis.inventory.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Mirrors order.confirmed / order.cancelled — only the orderId matters */
@Data @NoArgsConstructor @AllArgsConstructor
public class OrderStatusEvent {
    private String orderId;
    private String status;   // CONFIRMED | CANCELLED | PAYMENT_FAILED
}
