package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * MongoDB document storing daily analytics for a single product.
 * Collection: "product_analytics"
 *
 * Design notes:
 *  - One document per product per day (enforced by compound unique index).
 *  - Counters are incremented using MongoDB $inc — no read-modify-write.
 *  - Aggregated nightly from user_activity events via a scheduled job.
 *  - Used by the admin dashboard for sales charts and the AI service for
 *    ranking signals (trending, bestseller detection).
 */
@Document(collection = "product_analytics")
@CompoundIndexes({
    @CompoundIndex(name = "idx_analytics_product_date",
                   def = "{'productId': 1, 'date': -1}",
                   unique = true),
    @CompoundIndex(name = "idx_analytics_date_revenue",
                   def = "{'date': -1, 'revenue': -1}"),
    @CompoundIndex(name = "idx_analytics_date_purchases",
                   def = "{'date': -1, 'purchaseCount': -1}"),
    @CompoundIndex(name = "idx_analytics_date_views",
                   def = "{'date': -1, 'views': -1}"),
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductAnalytics {

    @Id
    private String id;

    @Indexed
    private String    productId;

    /** The calendar day this analytics record covers (UTC). */
    @Indexed
    private LocalDate date;

    // ── Engagement counters ($inc updated in real-time) ──
    private int views;
    private int clicks;
    private int addToCartCount;
    private int wishlistCount;
    private int purchaseCount;

    // ── Revenue ──────────────────────────────────────────
    private BigDecimal revenue;          // Total GMV for this product on this day

    // ── Search performance ───────────────────────────────
    private int    searchAppearances;    // Times shown in search results
    private Double searchClickRate;      // CTR from search results
    private Double averagePosition;      // Avg rank in search results

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
