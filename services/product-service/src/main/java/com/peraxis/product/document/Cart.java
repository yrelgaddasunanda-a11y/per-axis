package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB document representing a shopping cart.
 * Collection: "carts"
 *
 * Design notes:
 *  - Carts are stored in MongoDB as the source of truth.
 *  - A serialized copy is also written to Redis (TTL-keyed by userId/sessionId)
 *    for sub-millisecond reads during checkout flow.
 *  - Guest carts use sessionId; authenticated carts use userId.
 *  - On login, session cart is merged into the user's existing cart.
 */
@Document(collection = "carts")
@CompoundIndexes({
    @CompoundIndex(name = "idx_cart_user",    def = "{'userId': 1}",    unique = true,
                   sparse = true),   // sparse = null userId rows are excluded
    @CompoundIndex(name = "idx_cart_session", def = "{'sessionId': 1}", unique = true,
                   sparse = true),
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cart {

    @Id
    private String id;

    // ── Owner ────────────────────────────────────────────
    @Indexed(sparse = true)
    private String userId;      // Null for guest carts

    @Indexed(sparse = true)
    private String sessionId;   // Used for guest cart identification

    // ── Items ────────────────────────────────────────────
    @Builder.Default
    private List<CartItem> items = new ArrayList<>();

    // ── Pricing ──────────────────────────────────────────
    private BigDecimal subtotal;

    private String     appliedCouponCode;
    private BigDecimal discountAmount;

    // ── Lifecycle ────────────────────────────────────────
    private Instant lastActivityAt;

    /**
     * TTL for MongoDB TTL index:
     * - Authenticated users: 30 days from lastActivityAt
     * - Guests:              7 days  from lastActivityAt
     * Set this field accordingly at the service layer.
     */
    private Instant expiresAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    // ════════════════════════════════════════════════════
    //  EMBEDDED: CartItem
    // ════════════════════════════════════════════════════

    /**
     * A single line item inside the cart.
     * Prices are snapshotted at the time of add-to-cart.
     * A staleness check (stock, price) runs at checkout.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItem {
        private String productId;
        private String productName;
        private String productImage;   // Primary image URL

        private String variantId;
        private String variantName;    // e.g. "Red / XL"

        private int        quantity;
        private BigDecimal unitPrice;   // Snapshotted at add-to-cart time
        private BigDecimal totalPrice;  // unitPrice × quantity

        /**
         * Current available stock — refreshed periodically
         * so the cart UI can warn "only 2 left!"
         */
        private int stock;
    }
}
