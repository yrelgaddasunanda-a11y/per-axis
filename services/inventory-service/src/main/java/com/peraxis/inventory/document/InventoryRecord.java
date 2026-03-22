package com.peraxis.inventory.document;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "inventory_records")
@CompoundIndexes({
    @CompoundIndex(name = "idx_product_variant", def = "{'productId': 1, 'variantId': 1}", unique = true)
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class InventoryRecord {

    @Id
    private String id;

    @Indexed
    private String productId;

    private String variantId;    // null = base product
    private String sku;

    private int currentStock;    // physical units in warehouse
    private int reservedStock;   // held by pending orders
    private int totalSold;       // cumulative sold units

    private int lowStockThreshold;         // alert when availableStock ≤ this
    private String warehouseLocation;      // e.g. "A-12-B"

    private Instant lastRestockedAt;

    @Builder.Default
    private List<RestockEntry> restockHistory = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    // ── Derived ────────────────────────────────────────────────
    /** availableStock = currentStock - reservedStock */
    public int getAvailableStock() {
        return Math.max(0, currentStock - reservedStock);
    }

    public boolean isLowStock() {
        return getAvailableStock() <= lowStockThreshold && getAvailableStock() > 0;
    }

    public boolean isOutOfStock() {
        return getAvailableStock() <= 0;
    }

    // ── Nested ─────────────────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RestockEntry {
        private int quantity;
        private Instant date;
        private String note;
    }
}
