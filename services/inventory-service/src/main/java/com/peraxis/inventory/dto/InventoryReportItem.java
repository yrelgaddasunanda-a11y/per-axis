package com.peraxis.inventory.dto;

import lombok.Builder;
import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data @Builder
public class InventoryReportItem {
    private String productId;
    private String variantId;
    private String sku;
    private int currentStock;
    private int reservedStock;
    private int availableStock;
    private int totalSold;
    private int lowStockThreshold;
    private boolean lowStock;
    private boolean outOfStock;
    private String warehouseLocation;
    private Instant lastRestockedAt;
    private Instant updatedAt;
}
