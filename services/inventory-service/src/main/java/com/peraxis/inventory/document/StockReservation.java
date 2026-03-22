package com.peraxis.inventory.document;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "stock_reservations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StockReservation {

    @Id
    private String id;

    @Indexed(unique = true)
    private String orderId;

    private List<ReservationItem> items;

    private ReservationStatus status;

    @Indexed
    private Instant expiresAt;     // Reservation auto-expires after 30 min

    @CreatedDate
    private Instant createdAt;

    // ── Status enum ────────────────────────────────────────────
    public enum ReservationStatus {
        RESERVED,     // stock is held, waiting for payment
        CONFIRMED,    // payment received, stock is sold
        RELEASED      // order failed/cancelled, stock restored
    }

    // ── Nested reservation line ────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ReservationItem {
        private String productId;
        private String variantId;
        private String sku;
        private int quantity;
    }
}
